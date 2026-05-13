package model;

import java.io.Serializable;
import java.util.List;

public class Question implements Serializable {
    private static final long serialVersionUID = 1L;

    private String question;
    private int points; // Pontuação da pergunta
    private int correct; // Índice da resposta correta (0-based, como no JSON)
    private List<String> options;
    private boolean team; // true for team questions, false for individual

    public Question() {
    }

    public Question(String question, int points, int correct, List<String> options) {
        this.question = question;
        this.points = points;
        this.correct = correct;
        this.options = options;
    }

    public String getQuestion() {
        return question;
    }

    public List<String> getOptions() {
        return options;
    }

    public int getCorrect() {
        return correct;
    }

    public int getPoints() {
        return points;
    }

    public boolean isTeam() {
        return team;
    }

    public void setTeam(boolean team) {
        this.team = team;
    }
}
