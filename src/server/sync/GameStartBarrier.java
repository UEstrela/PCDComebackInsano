package server.sync;

import server.GameHandler;

/**
 * Barreira genérica para coordenar o início do jogo.
 * Implementada com variáveis condicionais (wait/notifyAll) — sem bibliotecas Java.
 *
 * Cada ClientThread (DealWithClient) chama await() após registar o jogador.
 * Quando o último jogador esperado chegar, a barreira lança gameHandler.start()
 * e desbloqueia todas as threads à espera.
 *
 * Requisito 4.5 do enunciado: "a instância de GameHandler apenas será lançada
 * (método start) quando todos os jogadores previstos no jogo tenham sido registados"
 */
public class GameStartBarrier {

    private final int parties;          // Total de jogadores esperados
    private int arrived = 0;            // Jogadores já registados
    private final GameHandler gameHandler;
    private boolean gameStarted = false;

    public GameStartBarrier(int parties, GameHandler gameHandler) {
        this.parties = parties;
        this.gameHandler = gameHandler;
    }

    /**
     * Chamado por cada ClientThread após o jogador se registar.
     * Bloqueia até todos os jogadores estarem presentes.
     * O último a chegar dispara gameHandler.start() e notifica todos.
     */
    public synchronized void await() throws InterruptedException {
        arrived++;

        if (arrived == parties) {
            // Último jogador — lançar o GameHandler e notificar todos
            if (!gameStarted) {
                gameStarted = true;
                gameHandler.start();
            }
            notifyAll();
        } else {
            // Aguardar que todos os jogadores cheguem
            while (arrived < parties) {
                wait();
            }
        }
    }

    public synchronized int getArrived() {
        return arrived;
    }
}
