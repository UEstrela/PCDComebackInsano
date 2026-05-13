package server.handlers;

import model.Player;
import model.Question;
import model.Team;
import server.*;

import shared.*;
import server.ClientConnection;

public class AnswerHandler {
    private final GameSessionManager sessionManager;

    public AnswerHandler(GameSessionManager sessionManager) {
        this.sessionManager = sessionManager;
    }

    public void handle(AnswerMessage msg, ClientConnection client) {
        String username = msg.getUsername();
        int selectedOption = msg.getSelectedOption();

        // Find the player's session
        for (GameSession session : sessionManager.getActiveSessions().values()) {
            Player player = session.getPlayer(username);
            if (player != null) {
                // Process the answer
                processAnswer(session, player, selectedOption);
                // Don't send confirmation to avoid stream corruption
                // Client provides immediate visual feedback instead
                return;
            }
        }

        // Player not found in any active session
        // Don't send error message to avoid stream issues
        System.err.println("ERROR: Player " + username + " not found in any active game");
    }

    private void processAnswer(GameSession session, Player player, int selectedOption) {
        // Check if player has already answered this round
        if (player.hasSubmittedAnswer()) {
            System.out.println("Player " + player.getUsername() + " tried to submit multiple answers - ignoring");
            return;
        }

        // Mark player as having answered
        player.setHasAnswered(true);

        // Check if answer is correct (0-based indexing)
        int correctAnswer = session.getCurrentQuestion().getCorrect();
        boolean isCorrect = (selectedOption == correctAnswer);

        System.out.println("Player " + player.getUsername() + " selected option " + selectedOption + " (0-based), correct is " + correctAnswer + " (0-based) - " + (isCorrect ? "CORRECT" : "INCORRECT"));

        if (session.getCurrentQuestion().isTeam()) {
            // For team questions, submit to team barrier
            Team team = session.getTeams().get(player.getTeamId());
            if (team != null && team.getBarrier() != null) {
                team.getBarrier().submit(isCorrect, player.getUsername());
            }
        } else {
            // For individual questions, use the latch
            session.playerAnswered(player, isCorrect);
        }
    }
}
