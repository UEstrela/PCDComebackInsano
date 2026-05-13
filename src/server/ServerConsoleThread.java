package server;

import java.util.Map;
import java.util.Scanner;

public class ServerConsoleThread extends Thread {
    private final GameSessionManager sessionManager;
    private final Scanner scanner;

    public ServerConsoleThread(GameSessionManager sessionManager) {
        this.sessionManager = sessionManager;
        this.scanner = new Scanner(System.in);
    }

    @Override
    public void run() {
        System.out.println("Server console ready. Commands:");
        System.out.println("  new <numTeams> <playersPerTeam> <numQuestions>");
        System.out.println("  list");
        System.out.println("  exit");

        while (!Thread.interrupted()) {
            try {
                System.out.print("> ");
                String command = scanner.nextLine().trim();

                if (command.startsWith("new ")) {
                    handleNewGame(command);
                } else if (command.equals("list")) {
                    handleListGames();
                } else if (command.equals("exit")) {
                    System.out.println("Shutting down server...");
                    System.exit(0);
                } else if (!command.isEmpty()) {
                    System.out.println("Unknown command: " + command);
                }
            } catch (Exception e) {
                System.err.println("Error processing command: " + e.getMessage());
            }
        }
    }

    private void handleNewGame(String command) {
        try {
            String[] parts = command.split("\\s+");
            if (parts.length != 4) {
                System.out.println("Usage: new <numTeams> <playersPerTeam> <numQuestions>");
                return;
            }

            int numTeams = Integer.parseInt(parts[1]);
            int playersPerTeam = Integer.parseInt(parts[2]);
            int numQuestions = Integer.parseInt(parts[3]);

            if (numTeams < 2 || numTeams > 4) {
                System.out.println("Number of teams must be between 2 and 4");
                return;
            }

            if (playersPerTeam < 1 || playersPerTeam > 5) {
                System.out.println("Players per team must be between 1 and 5");
                return;
            }

            if (numQuestions < 1 || numQuestions > 20) {
                System.out.println("Number of questions must be between 1 and 20");
                return;
            }

            GameSession session = sessionManager.createSession(numTeams, playersPerTeam, numQuestions);
            System.out.println("Created game: " + session.getGameCode());
            System.out.println("Waiting for " + (numTeams * playersPerTeam) + " players to join...");
            System.out.println("Team IDs: 1-" + numTeams);

        } catch (NumberFormatException e) {
            System.out.println("Invalid number format");
        }
    }

    private void handleListGames() {
        Map<String, GameSession> sessions = sessionManager.getActiveSessions();

        if (sessions.isEmpty()) {
            System.out.println("No active games");
            return;
        }

        System.out.println("Active games:");
        for (GameSession session : sessions.values()) {
            String status = session.isGameStarted() ? "Running" : "Waiting";
            int connected = session.getConnectedPlayersCount();
            int total = session.getTotalPlayers();
            System.out.printf("  %s: %s (%d/%d players)%n",
                session.getGameCode(), status, connected, total);
        }
    }

    // Helper methods to access GameSession private fields
    private static class GameSessionAccessor {
        // This would need to be added to GameSession as public methods
    }
}
