package server;

import model.*;
import server.sync.*;
import shared.*;

import java.util.*;
import java.util.List;
import java.util.ArrayList;

public class GameSession implements Runnable {
    private final String gameCode;
    private final int numTeams;
    private final int playersPerTeam;
    private final int totalPlayers;
    private final int numQuestions;

    private final Map<String, Player> players = new HashMap<>();
    private final Map<String, Team> teams = new HashMap<>();
    private final Map<String, ClientConnection> clientConnections = new HashMap<>();
    private final ModifiedCountdownLatch startLatch;

    private Quiz quiz;
    private volatile boolean gameStarted = false;
    private volatile boolean gameEnded = false;

    // Current round state
    private ModifiedCountdownLatch currentLatch;
    private Question currentQuestion;

    public GameSession(String gameCode, int numTeams, int playersPerTeam, int numQuestions) {
        this.gameCode = gameCode;
        this.numTeams = numTeams;
        this.playersPerTeam = playersPerTeam;
        this.numQuestions = numQuestions;
        this.totalPlayers = numTeams * playersPerTeam;
        this.startLatch = new ModifiedCountdownLatch(1, 0, 0, totalPlayers);

        loadQuiz();
        initializeTeams();
    }

    private void loadQuiz() {
        GameState gameState = new GameState();
        gameState.loadAllQuestions("quizzes.json");
        this.quiz = gameState.getAvailableQuestions();
    }

    private void initializeTeams() {
        for (int i = 0; i < numTeams; i++) {
            String teamId = String.valueOf(i + 1);
            teams.put(teamId, new Team(teamId));
        }
    }

    public synchronized boolean addPlayer(Player player) {
        if (players.containsKey(player.getUsername())) {
            return false;
        }

        Team team = teams.get(player.getTeamId());
        if (team == null || team.getPlayers().size() >= playersPerTeam) {
            return false;
        }

        players.put(player.getUsername(), player);
        team.addPlayer(player);
        return true;
    }

    public synchronized void addClientConnection(String username, ClientConnection connection) {
        clientConnections.put(username, connection);
    }

    public synchronized void removePlayer(String username) {
        Player player = players.remove(username);
        if (player != null) {
            Team team = teams.get(player.getTeamId());
            if (team != null) {
                team.removePlayer(player);
            }
        }
    }

    public synchronized void removeClientConnection(String username) {
        clientConnections.remove(username);
    }

    public synchronized Player getPlayer(String username) {
        return players.get(username);
    }

    public synchronized Map<String, Player> getPlayers() {
        return new HashMap<>(players);
    }

    public ModifiedCountdownLatch getStartLatch() {
        return startLatch;
    }

    public String getGameCode() {
        return gameCode;
    }

    public boolean isGameStarted() {
        return gameStarted;
    }

    public int getTotalPlayers() {
        return totalPlayers;
    }

    public int getConnectedPlayersCount() {
        return players.size();
    }

    public boolean canContinueGame() {
        if (players.size() < 2) {
            return false; // Need at least 2 players
        }

        // Count teams with at least one player
        long teamsWithPlayers = teams.values().stream()
                .filter(team -> !team.getPlayers().isEmpty())
                .count();

        return teamsWithPlayers >= 2; // Need at least 2 teams with players
    }

    public Question getCurrentQuestion() {
        return currentQuestion;
    }

    public void playerAnswered(Player player, boolean isCorrect) {
        if (currentLatch != null && !currentQuestion.isTeam()) {
            int factor = currentLatch.countdown();
            int points = isCorrect ? currentQuestion.getPoints() * factor : 0;
            player.addScore(points);
        }
    }

    public synchronized Map<String, Team> getTeams() {
        return new HashMap<>(teams);
    }

    private void broadcast(Message message) {
        // Create a list to avoid ConcurrentModificationException
        List<String> toRemove = new ArrayList<>();
        for (Map.Entry<String, ClientConnection> entry : clientConnections.entrySet()) {
            ClientConnection connection = entry.getValue();
            if (!connection.isRunning()) {
                toRemove.add(entry.getKey());
            } else {
                try {
                    connection.send(message);
                } catch (Exception e) {
                    // Connection failed, mark for removal
                    toRemove.add(entry.getKey());
                    connection.disconnect();
                }
            }
        }
        // Remove disconnected connections
        for (String username : toRemove) {
            clientConnections.remove(username);
        }
    }

    @Override
    public void run() {
        try {
            System.out.println("Game " + gameCode + ": Waiting for " + totalPlayers + " players...");
            startLatch.await();

            System.out.println("Game " + gameCode + ": All players connected! Starting game...");
            gameStarted = true;

            // Send countdown start signal to all clients simultaneously
            broadcast(new StartGameMessage(3));
            Thread.sleep(3500); // Give clients time to prepare countdown

            for (int i = 0; i < numQuestions && !gameEnded; i++) {
                Question question = quiz.getRandomQuestion();
                if (question == null) {
                    System.out.println("Game " + gameCode + ": No more questions available, ending game");
                    break;
                }

                broadcast(new QuestionMessage(question, 30));

                if (question.isTeam()) {
                    handleTeamRound(question);
                } else {
                    handleIndividualRound(question);
                }

                broadcast(new ScoreboardMessage(getScoreboard()));
                Thread.sleep(5500);
            }

            broadcast(new GameOverMessage(getFinalScoreboard()));
            endGame();

        } catch (InterruptedException e) {
            System.out.println("Game " + gameCode + " interrupted");
            endGame();
        }
    }



    private void handleIndividualRound(Question question) throws InterruptedException {
        currentQuestion = question;
        currentLatch = new ModifiedCountdownLatch(2, 2, 30000, totalPlayers);

        for (Player player : players.values()) {
            player.setHasAnswered(false);
        }

        currentLatch.await(30000);
    }

    private void handleTeamRound(Question question) throws InterruptedException {
        currentQuestion = question;

        BarrierAction barrierAction = (barrier) -> {
            int points = barrier.getQuestion().getPoints();
            if (barrier.getCorrectCount() == barrier.getParties()) {
                return points;
            } else if (barrier.getCorrectCount() > 0) {
                return points;
            } else {
                return 0;
            }
        };

        int activeTeams = 0;
        for (Team team : teams.values()) {
            if (team.getPlayers().size() > 0) {
                activeTeams++;
            }
        }

        ModifiedCountdownLatch teamLatch = new ModifiedCountdownLatch(1, 1, 30000, activeTeams);
        List<Thread> teamThreads = new ArrayList<>();

        for (Team team : teams.values()) {
            int teamSize = team.getPlayers().size();
            if (teamSize > 0) {
                CustomTeamBarrier barrier = new CustomTeamBarrier(teamSize, barrierAction, question);
                team.setBarrier(barrier);

                Thread teamThread = new Thread(() -> {
                    try {
                        barrier.await();
                    } catch (InterruptedException e) {
                        System.out.println("Team " + team.getTeamId() + " thread interrupted");
                    } finally {
                        teamLatch.countdown();
                    }
                });
                teamThread.start();
                teamThreads.add(teamThread);
            }
        }

        for (Player player : players.values()) {
            player.setHasAnswered(false);
        }

        // Wait for all teams to complete barrier await
        boolean allDone = teamLatch.await(30000);
        if (!allDone) {
            // Interrupt remaining threads
            for (Thread t : teamThreads) {
                if (t.isAlive()) {
                    t.interrupt();
                }
            }
        }

        // Now score all teams in main thread
        for (Team team : teams.values()) {
            if (team.getPlayers().size() > 0 && team.getBarrier() != null) {
                int points = question.getPoints();
                boolean allCorrect = team.getBarrier().getCorrectCount() == team.getBarrier().getParties();
                int scorePerCorrect = allCorrect ? points * 2 : points;

                for (Player player : team.getPlayers()) {
                    Boolean correct = team.getBarrier().getPlayerCorrectness().get(player.getUsername());
                    if (correct != null && correct) {
                        player.addScore(scorePerCorrect);
                    }
                }
            }
        }
    }

    private List<PlayerScore> getScoreboard() {
        List<PlayerScore> scores = new ArrayList<>();
        for (Player player : players.values()) {
            scores.add(new PlayerScore(player.getUsername(), player.getCurrentScore(), player.getTeamId()));
        }
        scores.sort((a, b) -> Integer.compare(b.getScore(), a.getScore()));
        return scores;
    }

    private List<PlayerScore> getFinalScoreboard() {
        return getScoreboard();
    }

    public void endGameEarly() {
        if (gameEnded) return; // Already ending

        gameEnded = true;
        System.out.println("Game " + gameCode + ": Ending early due to insufficient players");

        // Send early game over message with termination flag
        broadcast(new GameOverMessage(getFinalScoreboard(), true));

        for (ClientConnection connection : clientConnections.values()) {
            connection.disconnect();
        }

        GameSessionManager.getInstance().removeSession(gameCode);
    }

    private void endGame() {
        gameEnded = true;

        for (ClientConnection connection : clientConnections.values()) {
            connection.disconnect();
        }

        GameSessionManager.getInstance().removeSession(gameCode);
    }
}
