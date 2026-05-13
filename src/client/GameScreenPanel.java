package client;

import model.Question;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.awt.image.BufferedImage;

public class GameScreenPanel extends JPanel {
    private BufferedImage logo;
    private Question[] questions;
    private int currentQuestionIndex;
    private Runnable onQuestionAnswered;
    private Runnable onGameFinished;
    private java.util.function.IntConsumer onAnswerSelected;
    private JPanel questionContainer;
    private java.util.List<AnswerButton> currentButtons = new java.util.ArrayList<>();
    private JLabel typeLabel;
    private javax.swing.Timer questionTimer;
    private int remainingTime;
    private String questionTypeText;

    public GameScreenPanel(BufferedImage logo, Question[] questions, Runnable onQuestionAnswered, Runnable onGameFinished) {
        this(logo, questions, onQuestionAnswered, onGameFinished, null);
    }

    public GameScreenPanel(BufferedImage logo, Question[] questions, Runnable onQuestionAnswered, Runnable onGameFinished, java.util.function.IntConsumer onAnswerSelected) {
        this.logo = logo;
        this.questions = questions;
        this.onQuestionAnswered = onQuestionAnswered;
        this.onGameFinished = onGameFinished;
        this.onAnswerSelected = onAnswerSelected;
        setLayout(new BorderLayout());

        add(new LogoPanel(logo), BorderLayout.NORTH);

        questionContainer = new JPanel(new BorderLayout());
        add(questionContainer, BorderLayout.CENTER);
    }

    public void showQuestion(int index) {
        currentQuestionIndex = index;
        questionContainer.removeAll();
        if (index >= questions.length) {
            onGameFinished.run();
            return;
        }

        Question q = questions[index];

        JLabel questionLabel = new JLabel("<html><center>" + q.getQuestion() + "</center></html>");
        questionLabel.setFont(new Font("Arial", Font.BOLD, 22));
        questionLabel.setHorizontalAlignment(SwingConstants.CENTER);

        JPanel labelPanel = new JPanel(new BorderLayout());
        labelPanel.setPreferredSize(new Dimension(800, 100));
        labelPanel.setMaximumSize(labelPanel.getPreferredSize());
        labelPanel.setBorder(new EmptyBorder(10, 10, 20, 10));
        labelPanel.add(questionLabel, BorderLayout.CENTER);

        JPanel answersPanel = createAdaptiveAnswerPanel(q.getOptions().toArray(new String[0]));

        questionContainer.add(labelPanel, BorderLayout.NORTH);

        questionContainer.add(answersPanel, BorderLayout.CENTER);

        questionContainer.revalidate();
        questionContainer.repaint();
    }

    public void showQuestion(Question question, int timerSeconds) {
        // Stop any existing timer
        if (questionTimer != null) {
            questionTimer.stop();
        }

        questionContainer.removeAll();
        currentButtons.clear(); // Reset button list for new question

        remainingTime = timerSeconds;
        questionTypeText = question.isTeam() ? "Team Question" : "Individual Question";

        // Create type label with timer
        typeLabel = new JLabel("<html><center><i>" + questionTypeText + " - " + remainingTime + "s</i></center></html>");
        typeLabel.setFont(new Font("Arial", Font.ITALIC, 16));
        typeLabel.setForeground(Color.GRAY);
        typeLabel.setHorizontalAlignment(SwingConstants.CENTER);

        // Start countdown timer
        questionTimer = new javax.swing.Timer(1000, e -> {
            remainingTime--;
            typeLabel.setText("<html><center><i>" + questionTypeText + " - " + remainingTime + "s</i></center></html>");
            if (remainingTime <= 0) {
                questionTimer.stop();
                // Disable all buttons when time runs out
                for (AnswerButton button : currentButtons) {
                    button.setEnabled(false);
                    button.setText("<html><center><b>Time's up!</b></center></html>");
                }
            }
        });
        questionTimer.start();

        // Question label
        JLabel questionLabel = new JLabel("<html><center>" + question.getQuestion() + "</center></html>");
        questionLabel.setFont(new Font("Arial", Font.BOLD, 22));
        questionLabel.setHorizontalAlignment(SwingConstants.CENTER);

        // Create label panel with question and type
        JPanel labelPanel = new JPanel(new BorderLayout());
        labelPanel.setPreferredSize(new Dimension(800, 120));
        labelPanel.setMaximumSize(labelPanel.getPreferredSize());
        labelPanel.setBorder(new EmptyBorder(10, 10, 10, 10));
        labelPanel.add(questionLabel, BorderLayout.CENTER);
        labelPanel.add(typeLabel, BorderLayout.SOUTH);

        // Answers panel
        JPanel answersPanel = createAdaptiveAnswerPanel(question.getOptions().toArray(new String[0]));

        questionContainer.add(labelPanel, BorderLayout.NORTH);
        questionContainer.add(answersPanel, BorderLayout.CENTER);

        questionContainer.revalidate();
        questionContainer.repaint();
    }

    private JPanel createAdaptiveAnswerPanel(String[] options) {
        int total = options.length;
        int maxLength = 0;
        for (String opt : options) maxLength = Math.max(maxLength, opt.length());

        // Decide perRow based on total and text length
        int perRow;
        if (total == 4) {
            perRow = (maxLength > 50) ? 2 : 4;
        } else if (total == 3) {
            perRow = (maxLength > 50) ? 1 : 2;
        } else if (total == 2) {
            perRow = (maxLength > 50) ? 1 : 2;
        } else {
            perRow = 1;
        }

        JPanel container = new JPanel(new GridBagLayout());
        container.setBorder(new EmptyBorder(0, 50, 0, 50)); // Horizontal padding
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.gridx = 0;
        gbc.weightx = 1.0;
        gbc.weighty = 0.0;
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.insets = new Insets(5, 0, 5, 0);

        int used = 0;
        int rowIndex = 0;

        while (used < total) {
            int buttonsInThisRow = Math.min(perRow, total - used);
            JPanel row = new JPanel(new GridLayout(1, buttonsInThisRow, 10, 10));
            for (int i = 0; i < buttonsInThisRow; i++, used++) {
                final int answerIndex = used; // 0-based indexing to match JSON
                AnswerButton btn = new AnswerButton(options[used], used);
                currentButtons.add(btn); // Track this button
                btn.addActionListener((ActionEvent e) -> {
                    // Disable ALL buttons immediately to prevent multiple clicks
                    for (AnswerButton button : currentButtons) {
                        button.setEnabled(false);
                    }

                    if (onAnswerSelected != null) {
                        onAnswerSelected.accept(answerIndex);
                    } else {
                        // Fallback to old behavior
                        onQuestionAnswered.run();
                    }
                });
                row.add(btn);
            }
            gbc.gridy = rowIndex++;
            container.add(row, gbc);
        }

        return container;
    }



    static class AnswerButton extends JButton {
        public AnswerButton(String text, int index) {
            super("<html><center><b>" + text + "</b></center></html>");
            setFont(new Font("Arial", Font.BOLD, 16));
            setForeground(Color.BLACK);
            setFocusPainted(false);
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));

            // PADDING
            int topBottom = (text.length() < 10) ? 25 : 15;
            setMargin(new Insets(topBottom, 20, topBottom, 20));

            // Different Colors depending on index
            switch (index % 4) {
                case 0: setBackground(new Color(0xE7, 0x4C, 0x3C)); break; // Red
                case 1: setBackground(new Color(0x34, 0x98, 0xDB)); break; // Blue
                case 2: setBackground(new Color(0xF1, 0xC4, 0x0F)); break; // Yellow
                case 3: setBackground(new Color(0x2E, 0xCC, 0x71)); break; // Green
            }
        }
    }
}
