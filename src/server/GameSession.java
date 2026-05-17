package server;

import model.*;
import server.sync.*;
import shared.*;

import java.util.*;
import java.util.List;
import java.util.ArrayList;

/**
 * Contentor de dados de uma sessão de jogo.
 *
 * Gere os dados do jogo: jogadores, equipas, conexões, pergunta atual e latch.
 * A lógica do ciclo do jogo foi movida para GameHandler (requisito 1.3).
 * O arranque do GameHandler é feito pela GameStartBarrier (requisito 4.5).
 */
public class GameSession {

    private final String gameCode;
    private final int numTeams;
    private final int playersPerTeam;
    private final int totalPlayers;
    private final int numQuestions;

    private final Map<String, Player> players = new HashMap<>();
    private final Map<String, Team> teams = new HashMap<>();
    private final Map<String, ClientConnection> clientConnections = new HashMap<>();

    // Thread dedicada ao ciclo do jogo (requisito 1.3)
    private final GameHandler gameHandler;

    // Barreira genérica que lança gameHandler.start() quando todos os jogadores entram (requisito 4.5)
    private final GameStartBarrier startBarrier;

    private Quiz quiz;
    private volatile boolean gameStarted = false;
    private volatile boolean gameEnded = false;

    // Estado da ronda atual (acedido pelo GameHandler e pelos handlers de resposta)
    private volatile ModifiedCountdownLatch currentLatch;
    private volatile Question currentQuestion;

    public GameSession(String gameCode, int numTeams, int playersPerTeam, int numQuestions) {
        this.gameCode = gameCode;
        this.numTeams = numTeams;
        this.playersPerTeam = playersPerTeam;
        this.numQuestions = numQuestions;
        this.totalPlayers = numTeams * playersPerTeam;

        loadQuiz();
        initializeTeams();

        // Criar o GameHandler (thread dedicada) — ainda não iniciado
        this.gameHandler = new GameHandler(this);

        // Criar a barreira que iniciará o GameHandler quando todos os jogadores se registarem
        this.startBarrier = new GameStartBarrier(totalPlayers, gameHandler);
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

    // -------------------------------------------------------------------------
    // Gestão de jogadores e conexões
    // -------------------------------------------------------------------------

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

    public synchronized Map<String, Team> getTeams() {
        return new HashMap<>(teams);
    }

    // -------------------------------------------------------------------------
    // Getters do estado do jogo
    // -------------------------------------------------------------------------

    public GameStartBarrier getStartBarrier() {
        return startBarrier;
    }

    public String getGameCode() {
        return gameCode;
    }

    public boolean isGameStarted() {
        return gameStarted;
    }

    public void setGameStarted(boolean started) {
        this.gameStarted = started;
    }

    public boolean isGameEnded() {
        return gameEnded;
    }

    public int getTotalPlayers() {
        return totalPlayers;
    }

    public int getNumQuestions() {
        return numQuestions;
    }

    public Quiz getQuiz() {
        return quiz;
    }

    public int getConnectedPlayersCount() {
        return players.size();
    }

    public boolean canContinueGame() {
        if (players.size() < 2) {
            return false;
        }
        long teamsWithPlayers = teams.values().stream()
                .filter(team -> !team.getPlayers().isEmpty())
                .count();
        return teamsWithPlayers >= 2;
    }

    // -------------------------------------------------------------------------
    // Estado da ronda atual (usado pelo GameHandler e AnswerHandler)
    // -------------------------------------------------------------------------

    public Question getCurrentQuestion() {
        return currentQuestion;
    }

    public synchronized void setCurrentQuestion(Question question) {
        this.currentQuestion = question;
    }

    public synchronized void setCurrentLatch(ModifiedCountdownLatch latch) {
        this.currentLatch = latch;
    }

    /**
     * Chamado pelo AnswerHandler quando um jogador responde a uma pergunta individual.
     * Faz countdown no latch e atribui a pontuação com o fator de bónus.
     */
    public void playerAnswered(Player player, boolean isCorrect) {
        ModifiedCountdownLatch latch = currentLatch;
        Question question = currentQuestion;
        if (latch != null && question != null && !question.isTeam()) {
            int factor = latch.countdown();
            int points = isCorrect ? question.getPoints() * factor : 0;
            player.addScore(points);
        }
    }

    // -------------------------------------------------------------------------
    // Broadcast e placar (usado pelo GameHandler)
    // -------------------------------------------------------------------------

    synchronized void broadcast(Message message) {
        List<String> toRemove = new ArrayList<>();
        for (Map.Entry<String, ClientConnection> entry : clientConnections.entrySet()) {
            ClientConnection connection = entry.getValue();
            if (!connection.isRunning()) {
                toRemove.add(entry.getKey());
            } else {
                try {
                    connection.send(message);
                } catch (Exception e) {
                    toRemove.add(entry.getKey());
                    connection.disconnect();
                }
            }
        }
        for (String username : toRemove) {
            clientConnections.remove(username);
        }
    }

    synchronized List<PlayerScore> getScoreboard() {
        List<PlayerScore> scores = new ArrayList<>();
        for (Player player : players.values()) {
            scores.add(new PlayerScore(player.getUsername(), player.getCurrentScore(), player.getTeamId()));
        }
        scores.sort((a, b) -> Integer.compare(b.getScore(), a.getScore()));
        return scores;
    }

    List<PlayerScore> getFinalScoreboard() {
        return getScoreboard();
    }

    // -------------------------------------------------------------------------
    // Terminar o jogo
    // -------------------------------------------------------------------------

    public void endGameEarly() {
        if (gameEnded) return;
        gameEnded = true;
        System.out.println("Game " + gameCode + ": Ending early due to insufficient players");
        broadcast(new GameOverMessage(getFinalScoreboard(), true));
        synchronized (this) {
            for (ClientConnection connection : clientConnections.values()) {
                connection.disconnect();
            }
        }
        GameSessionManager.getInstance().removeSession(gameCode);
    }

    void endGame() {
        gameEnded = true;
        synchronized (this) {
            for (ClientConnection connection : clientConnections.values()) {
                connection.disconnect();
            }
        }
        GameSessionManager.getInstance().removeSession(gameCode);
    }
}
