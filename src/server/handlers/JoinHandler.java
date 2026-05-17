package server.handlers;

import model.Player;
import server.*;
import shared.*;
import server.ClientConnection;

public class JoinHandler {
    private final GameSessionManager sessionManager;

    public JoinHandler(GameSessionManager sessionManager) {
        this.sessionManager = sessionManager;
    }

    public void handle(JoinMessage msg, ClientConnection client) {
        String username = msg.getUsername();
        String teamId = msg.getTeamId();
        String gameId = msg.getGameId();

        System.out.println("Player " + username + " joining team " + teamId + " in game " + gameId);

        // Validate username uniqueness
        if (!sessionManager.isUsernameAvailable(username)) {
            client.send(new ErrorMessage("Username already taken"));
            client.disconnect();
            return;
        }

        // Get or validate game session
        GameSession session = sessionManager.getSession(gameId);
        if (session == null) {
            client.send(new ErrorMessage("Game not found"));
            client.disconnect();
            return;
        }

        // Create player and add to session
        Player player = new Player(username, teamId);
        if (!session.addPlayer(player)) {
            client.send(new ErrorMessage("Cannot join team (full or invalid)"));
            client.disconnect();
            return;
        }

        // Register username globally
        sessionManager.registerUsername(username, gameId);

        // Add client connection to session
        session.addClientConnection(username, client);

        // Set connection metadata for disconnect handling
        client.setUsername(username);
        client.setGameId(gameId);

        // Informar o cliente que entrou com sucesso e está à espera dos restantes
        client.send(new WelcomeMessage("Welcome " + username + "! Waiting for other players..."));

        // Aguardar na barreira até todos os jogadores estarem registados.
        // O último jogador a chegar dispara gameHandler.start() (requisito 4.5).
        // Esta thread (ClientThread/DealWithClient) fica bloqueada aqui até todos entrarem,
        // depois continua o seu ciclo normal de processamento de mensagens.
        try {
            session.getStartBarrier().await();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}
