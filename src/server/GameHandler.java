package server;

import model.*;
import server.sync.*;
import shared.*;

import java.util.*;

/**
 * Thread dedicada à gestão de cada jogo, incluindo o cronómetro decrescente de cada ronda.
 *
 * Requisito 1.3 do enunciado: "a gestão de cada jogo, incluindo o cronómetro decrescente
 * da ronda, deve ser feita por uma thread dedicada, designada GameHandler."
 *
 * Esta instância é lançada pelo método start(), disparado pela GameStartBarrier
 * quando todos os jogadores previstos se registam (requisito 4.5).
 */
public class GameHandler extends Thread {

    private final GameSession session;

    public GameHandler(GameSession session) {
        this.session = session;
    }

    @Override
    public void run() {
        try {
            System.out.println("Game " + session.getGameCode() + ": All players connected! Starting game...");
            session.setGameStarted(true);

            // Sinal de início com contagem decrescente para os clientes
            session.broadcast(new StartGameMessage(3));
            Thread.sleep(3500);

            int numQuestions = session.getNumQuestions();
            Quiz quiz = session.getQuiz();

            for (int i = 0; i < numQuestions && !session.isGameEnded(); i++) {
                Question question = quiz.getRandomQuestion();
                if (question == null) {
                    System.out.println("Game " + session.getGameCode() + ": No more questions available, ending game");
                    break;
                }

                session.broadcast(new QuestionMessage(question, 30));

                // Alternar entre ronda individual e de equipa (per order in quiz)
                if (question.isTeam()) {
                    handleTeamRound(question);
                } else {
                    handleIndividualRound(question);
                }

                // Placar após cada ronda (requisito 2.3)
                session.broadcast(new ScoreboardMessage(session.getScoreboard()));
                Thread.sleep(5500);
            }

            session.broadcast(new GameOverMessage(session.getFinalScoreboard()));
            session.endGame();

        } catch (InterruptedException e) {
            System.out.println("Game " + session.getGameCode() + " interrupted");
            session.endGame();
        }
    }

    /**
     * Ronda individual: usa ModifiedCountdownLatch com bónus para os primeiros a responder.
     *
     * Requisito 2.5: todos os jogadores enviam respostas individualmente.
     * Bónus (requisito 2.7 individual): primeiros 2 jogadores a responder recebem pontuação dobrada.
     */
    private void handleIndividualRound(Question question) throws InterruptedException {
        // bonusFactor=2 (dobro), bonusCount=2 (primeiros 2), waitPeriod=30s, count=totalPlayers
        ModifiedCountdownLatch latch = new ModifiedCountdownLatch(2, 2, 30000, session.getTotalPlayers());

        session.setCurrentQuestion(question);
        session.setCurrentLatch(latch);

        // Resetar flags de resposta de todos os jogadores
        for (Player player : session.getPlayers().values()) {
            player.setHasAnswered(false);
        }

        // Aguardar até todos responderem ou o tempo expirar (30 segundos)
        latch.await(30000);
    }

    /**
     * Ronda de equipa: usa CustomTeamBarrier por equipa com variáveis condicionais.
     *
     * Requisito 2.7 (equipa): "Caso todos acertem, têm a cotação duplicada.
     * Caso algum falhe, apenas será considerada a pontuação simples, sem nenhuma bonificação."
     *
     * Requisito 3.5: barreira implementada com variáveis condicionais.
     */
    private void handleTeamRound(Question question) throws InterruptedException {
        session.setCurrentQuestion(question);
        session.setCurrentLatch(null); // Rondas de equipa não usam o latch individual

        // barrierAction: calculado quando toda a equipa respondeu (ou timeout)
        BarrierAction barrierAction = (barrier) -> {
            int points = barrier.getQuestion().getPoints();
            if (barrier.getCorrectCount() == barrier.getParties()) {
                // Todos acertaram → pontuação duplicada
                return points * 2;
            } else if (barrier.getCorrectCount() > 0) {
                // Algum falhou → pontuação simples, sem bonificação (requisito 2.7)
                return points;
            } else {
                // Ninguém acertou → sem pontos
                return 0;
            }
        };

        Map<String, Team> teams = session.getTeams();
        List<Thread> teamThreads = new ArrayList<>();

        // Criar uma barreira por equipa e uma thread que aguarda o resultado
        for (Team team : teams.values()) {
            int teamSize = team.getPlayers().size();
            if (teamSize > 0) {
                CustomTeamBarrier barrier = new CustomTeamBarrier(teamSize, barrierAction, question);
                team.setBarrier(barrier);

                Thread teamThread = new Thread(() -> {
                    try {
                        // Aguarda até todos os membros da equipa responderem (ou timeout)
                        int score = barrier.await();

                        // Atribuir pontos apenas aos jogadores que acertaram
                        for (Player player : team.getPlayers()) {
                            Boolean correct = barrier.getPlayerCorrectness().get(player.getUsername());
                            if (correct != null && correct) {
                                player.addScore(score);
                            }
                        }
                    } catch (InterruptedException e) {
                        System.out.println("Team " + team.getTeamId() + " barrier thread interrupted");
                    }
                });

                teamThread.start();
                teamThreads.add(teamThread);
            }
        }

        // Resetar flags de resposta de todos os jogadores
        for (Player player : session.getPlayers().values()) {
            player.setHasAnswered(false);
        }

        // Aguardar que todas as threads de equipa terminem (35s = 30s barreira + margem)
        long deadline = System.currentTimeMillis() + 35000;
        for (Thread t : teamThreads) {
            long remaining = deadline - System.currentTimeMillis();
            if (remaining > 0) {
                t.join(remaining);
            }
            if (t.isAlive()) {
                t.interrupt();
            }
        }
    }
}
