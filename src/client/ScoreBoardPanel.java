package client;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.util.Arrays;
import java.util.List;

public class ScoreBoardPanel extends JPanel {
    private Runnable onBackToWaitingRoom;
    private JPanel scorePanel;

    public ScoreBoardPanel(BufferedImage logo, Runnable onBackToWaitingRoom) {
        this.onBackToWaitingRoom = onBackToWaitingRoom;
        setLayout(new BorderLayout());
        add(new LogoPanel(logo), BorderLayout.NORTH);

        scorePanel = new JPanel();
        scorePanel.setLayout(new BoxLayout(scorePanel, BoxLayout.Y_AXIS));
        scorePanel.setBorder(new EmptyBorder(20, 20, 20, 20));

        add(scorePanel, BorderLayout.CENTER);
    }

    public void updateScores(List<shared.PlayerScore> scores) {
        updateScores(scores, "Current Scores");
    }

    public void updateScores(List<shared.PlayerScore> scores, String title) {
        scorePanel.removeAll();

        if (scores == null || scores.isEmpty()) {
            JLabel noScoresLabel = new JLabel("No scores available");
            noScoresLabel.setAlignmentX(Component.CENTER_ALIGNMENT);
            scorePanel.add(noScoresLabel);
            return;
        }

        JLabel titleLabel = new JLabel(title);
        titleLabel.setFont(new Font("Arial", Font.BOLD, 22));
        titleLabel.setAlignmentX(Component.CENTER_ALIGNMENT);
        scorePanel.add(titleLabel);

        scorePanel.add(Box.createVerticalStrut(20));

        // Group scores by team
        java.util.Map<String, java.util.List<shared.PlayerScore>> teamScores = new java.util.HashMap<>();
        for (shared.PlayerScore score : scores) {
            teamScores.computeIfAbsent(score.getTeamId(), k -> new java.util.ArrayList<>()).add(score);
        }

        // Display each team's scores
        for (java.util.Map.Entry<String, java.util.List<shared.PlayerScore>> entry : teamScores.entrySet()) {
            String teamId = entry.getKey();
            java.util.List<shared.PlayerScore> teamPlayers = entry.getValue();

            // Calculate team total
            int teamTotal = teamPlayers.stream().mapToInt(shared.PlayerScore::getScore).sum();

            JLabel teamLabel = new JLabel("Team " + teamId + ": " + teamTotal + " points");
            teamLabel.setFont(new Font("Arial", Font.BOLD, 18));
            teamLabel.setAlignmentX(Component.CENTER_ALIGNMENT);
            scorePanel.add(teamLabel);

            // Sort players by score descending
            teamPlayers.sort((a, b) -> Integer.compare(b.getScore(), a.getScore()));

            for (shared.PlayerScore player : teamPlayers) {
                JLabel playerLabel = new JLabel(player.getUsername() + ": " + player.getScore());
                playerLabel.setAlignmentX(Component.CENTER_ALIGNMENT);
                scorePanel.add(playerLabel);
            }

            scorePanel.add(Box.createVerticalStrut(15));
        }

        scorePanel.revalidate();
        scorePanel.repaint();
    }
}
