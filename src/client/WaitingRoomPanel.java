package client;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.util.List;
import java.util.Map;

public class WaitingRoomPanel extends JPanel {
    private Runnable onStartGame;
    private JPanel teamsPanel;

    public WaitingRoomPanel(BufferedImage logo, Runnable onStartGame) {
        this.onStartGame = onStartGame;
        setLayout(new BorderLayout());
        add(new LogoPanel(logo), BorderLayout.NORTH);

        teamsPanel = new JPanel(new GridLayout(1, 2, 10, 10));
        teamsPanel.setBorder(new EmptyBorder(20, 20, 20, 20));
        add(teamsPanel, BorderLayout.CENTER);

        JLabel statusLabel = new JLabel("Waiting for players...", SwingConstants.CENTER);
        statusLabel.setFont(new Font("Arial", Font.PLAIN, 18));
        statusLabel.setBorder(new javax.swing.border.EmptyBorder(20, 0, 20, 0));
        add(statusLabel, BorderLayout.SOUTH);
    }

    public void updateTeams(Map<String, List<String>> teamsData) {
        teamsPanel.removeAll();

        int teamIndex = 1;
        for (Map.Entry<String, List<String>> entry : teamsData.entrySet()) {
            JPanel teamPanel = new JPanel();
            teamPanel.setLayout(new BoxLayout(teamPanel, BoxLayout.Y_AXIS));
            teamPanel.setBorder(BorderFactory.createTitledBorder("Team " + entry.getKey()));

            List<String> players = entry.getValue();
            for (String player : players) {
                JLabel playerLabel = new JLabel(player);
                playerLabel.setAlignmentX(Component.CENTER_ALIGNMENT);
                teamPanel.add(playerLabel);
            }

            // Add empty slots if needed
            while (players.size() < 5) { // Assuming max 5 players per team
                JLabel emptyLabel = new JLabel("(waiting...)");
                emptyLabel.setAlignmentX(Component.CENTER_ALIGNMENT);
                emptyLabel.setForeground(Color.GRAY);
                teamPanel.add(emptyLabel);
                players.size(); 
            }

            teamsPanel.add(teamPanel);
            teamIndex++;
        }

        while (teamsPanel.getComponentCount() < 2) {
            JPanel emptyTeamPanel = new JPanel();
            emptyTeamPanel.setLayout(new BoxLayout(emptyTeamPanel, BoxLayout.Y_AXIS));
            emptyTeamPanel.setBorder(BorderFactory.createTitledBorder("Team " + teamsPanel.getComponentCount()));
            teamsPanel.add(emptyTeamPanel);
        }

        teamsPanel.revalidate();
        teamsPanel.repaint();
    }
}
