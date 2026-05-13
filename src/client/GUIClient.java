package client;

import model.Question;
import shared.*;

import javax.swing.*;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.awt.image.BufferedImage;
import java.io.File;
import java.util.List;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;
import javax.imageio.ImageIO;

public class GUIClient {
    private JFrame frame = new JFrame("IsKahoot");
    private JPanel mainPanel;
    private CardLayout cardLayout;
    private BufferedImage logo;

    private ServerConnection connection;
    private ClientMessageHandlers messageHandlers;
    private String username;
    private String teamId;
    private String gameId;

    private WaitingRoomPanel waitingRoomPanel;
    private GameScreenPanel gameScreenPanel;
    private ScoreBoardPanel scoreBoardPanel;
    private JPanel countdownPanel;

    private Question currentQuestion;
    private boolean gameStarted = false;
    private Timer countdownTimer;
    private int countdownValue = 3;
    private JLabel countdownLabel;

    public GUIClient(String ip, int port, String gameId, String teamId, String username) {
        this.gameId = gameId;
        this.teamId = teamId;
        this.username = username;

        try {
            logo = ImageIO.read(new File("logo.png"));
        } catch (Exception e) {
            e.printStackTrace();
        }

        initializeGUI();

        try {
            messageHandlers = new ClientMessageHandlers(this);
            connection = new ServerConnection(ip, port, messageHandlers);
            connection.startListening();

            connection.sendJoin(username, teamId, gameId);
            Thread.sleep(1000);

        } catch (Exception e) {
            JOptionPane.showMessageDialog(frame,
                "Failed to join game: " + e.getMessage(),
                "Connection Error",
                JOptionPane.ERROR_MESSAGE);
            System.exit(1);
        }
    }

    private void initializeGUI() {
        frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        frame.setSize(900, 700);
        frame.setTitle("IsKahoot (Game: " + gameId + " | Team: " + teamId + " | " + username + ")");

        cardLayout = new CardLayout();
        mainPanel = new JPanel(cardLayout);

        waitingRoomPanel = new WaitingRoomPanel(logo, this::startGameFromWaitingRoom);
        gameScreenPanel = new GameScreenPanel(logo, new Question[0], this::onQuestionAnswered, this::onGameFinished, this::onAnswerSelected);
        scoreBoardPanel = new ScoreBoardPanel(logo, this::backToWaitingRoom);
        countdownPanel = createCountdownPanel();

        mainPanel.add(waitingRoomPanel, "WaitingRoom");
        mainPanel.add(countdownPanel, "Countdown");
        mainPanel.add(gameScreenPanel, "Game");
        mainPanel.add(scoreBoardPanel, "ScoreBoard");

        frame.add(mainPanel);
        cardLayout.show(mainPanel, "WaitingRoom");
    }

    private JPanel createCountdownPanel() {
        JPanel panel = new JPanel(new BorderLayout());

        panel.add(new LogoPanel(logo), BorderLayout.NORTH);

        countdownLabel = new JLabel("3", SwingConstants.CENTER);
        countdownLabel.setFont(new Font("Arial", Font.BOLD, 120));
        countdownLabel.setForeground(new Color(52, 152, 219));

        JPanel centerPanel = new JPanel(new GridBagLayout());
        centerPanel.add(countdownLabel);

        panel.add(centerPanel, BorderLayout.CENTER);

        JLabel statusLabel = new JLabel("Game starting soon...", SwingConstants.CENTER);
        statusLabel.setFont(new Font("Arial", Font.PLAIN, 24));
        statusLabel.setBorder(new javax.swing.border.EmptyBorder(0, 0, 50, 0));
        panel.add(statusLabel, BorderLayout.SOUTH);

        return panel;
    }

    private void startCountdown(int timerSeconds) {
        countdownValue = timerSeconds;
        countdownLabel.setText(String.valueOf(timerSeconds));
        cardLayout.show(mainPanel, "Countdown");

        countdownTimer = new Timer(1000, new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                countdownValue--;
                if (countdownValue > 0) {
                    countdownLabel.setText(String.valueOf(countdownValue));
                } else {
                    countdownTimer.stop();
                    cardLayout.show(mainPanel, "Game");
                }
            }
        });
        countdownTimer.start();
    }

    private void startGameFromWaitingRoom() {
        JOptionPane.showMessageDialog(frame, "Waiting for all players to join...", "Waiting", JOptionPane.INFORMATION_MESSAGE);
    }

    private void showQuestion(Question question, int timer) {
        gameScreenPanel.showQuestion(question, timer);
    }



    private void showFinalResults(List<PlayerScore> scores) {
        scoreBoardPanel.updateScores(scores, "Final Results");

        cardLayout.show(mainPanel, "ScoreBoard");
    }

    private void showEarlyTerminationResults(List<PlayerScore> scores) {
        scoreBoardPanel.updateScores(scores, "Game Ended Early - Insufficient Players");

        cardLayout.show(mainPanel, "ScoreBoard");
    }

    private void onQuestionAnswered() {
    }

    private void onAnswerSelected(int answerIndex) {
        try {
            connection.sendAnswer(username, answerIndex);
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(frame,
                "Failed to send answer: " + ex.getMessage(),
                "Error",
                JOptionPane.ERROR_MESSAGE);
        }
    }

    private void onGameFinished() {
    }

    private void backToWaitingRoom() {
        cardLayout.show(mainPanel, "WaitingRoom");
    }

    // Message handlers
    public void handleStartGame(int timer) {
        gameStarted = true;
        startCountdown(timer);
    }

    public void handleQuestion(Question question, int timer) {
        currentQuestion = question;
        cardLayout.show(mainPanel, "Game");
        showQuestion(question, timer);
    }

    public void handleScoreboard(List<PlayerScore> scores) {
        cardLayout.show(mainPanel, "ScoreBoard");
        if (scores != null) {
            scoreBoardPanel.updateScores(scores);
        }
    }

    public void handleGameOver(GameOverMessage message) {
        List<PlayerScore> finalScores = message.getFinalScores();
        if (finalScores != null) {
            if (message.isEarlyTermination()) {
                showEarlyTerminationResults(finalScores);
            } else {
                showFinalResults(finalScores);
            }
        }
    }

    public void handleError(String message) {
        JOptionPane.showMessageDialog(frame,
            "Server Error: " + message,
            "Error",
            JOptionPane.ERROR_MESSAGE);
        System.exit(1);
    }

    public void handleWelcome(String message) {
        // Could show a welcome dialog or update status
    }

    public void open() {
        frame.setVisible(true);
    }

    public static void main(String[] args) {
        if (args.length < 5) {
            System.out.println("Usage: java GUIClient <ip> <port> <gameId> <teamId> <username>");
            System.out.println("Example: java GUIClient localhost 12345 1 1 player1");
            return;
        }

        String ip = args[0];
        int port = Integer.parseInt(args[1]);
        String gameId = args[2];
        String teamId = args[3];
        String username = args[4];

        SwingUtilities.invokeLater(() -> {
            GUIClient client = new GUIClient(ip, port, gameId, teamId, username);
            client.open();
        });
    }
}
