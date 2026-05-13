package model;

public class Player {

    private final String username;
    private final String teamId;
    private int currentScore;
    private transient boolean hasAnswered = false;
    private transient boolean lastAnswerCorrect = false;

    // Construtor
    public Player(String username, String teamId) {
        this.username = username;
        this.teamId = teamId;
        this.currentScore = 0;
    }

    // Métodos de Acesso (Getters)
    public String getUsername() {
        return username;
    }

    public String getTeamId() {
        return teamId;
    }

    public int getCurrentScore() {
        return currentScore;
    }

    public boolean hasAnswered() {
        return hasAnswered;
    }

    public boolean isLastAnswerCorrect() {
        return lastAnswerCorrect;
    }

    // Métodos de Modificação (Setters/Utilitários)
    public void addScore(int points) {
        this.currentScore += points;
    }

    public void setHasAnswered(boolean answered) {
        this.hasAnswered = answered;
    }

    public boolean hasSubmittedAnswer() {
        return hasAnswered;
    }

    public void setLastAnswerCorrect(boolean correct) {
        this.lastAnswerCorrect = correct;
    }

}
