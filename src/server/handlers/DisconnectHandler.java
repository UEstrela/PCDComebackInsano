package server.handlers;

import shared.*;
import server.ClientConnection;
import server.GameSession;
import server.GameSessionManager;

public class DisconnectHandler implements MessageHandler<DisconnectMessage, ClientConnection> {
    private final GameSessionManager sessionManager;

    public DisconnectHandler(GameSessionManager sessionManager) {
        this.sessionManager = sessionManager;
    }

    @Override
    public void handle(DisconnectMessage msg, ClientConnection client) {
        String username = client.getUsername();
        String gameId = client.getGameId();

        if (username != null && gameId != null) {
            System.out.println("Player " + username + " disconnected from game " + gameId);

            GameSession session = sessionManager.getSession(gameId);
            if (session != null) {
                session.removePlayer(username);
                session.removeClientConnection(username);

                // Check if game can continue with remaining players
                if (!session.canContinueGame()) {
                    System.out.println("Not enough players remaining, ending game " + gameId);
                    session.endGameEarly();
                }
            }

            sessionManager.unregisterUsername(username);
        } else {
            System.out.println("Cliente desconectou (unknown player)");
        }

        // This sets 'running' to false, which stops the loop in ClientThread
        client.disconnect();
    }
}
