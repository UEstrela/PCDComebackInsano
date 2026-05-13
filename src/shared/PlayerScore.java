package shared;

import java.io.Serializable;

public class PlayerScore implements Serializable {
    private String username;
    private int score;
    private String teamId;

    public PlayerScore(String username, int score, String teamId) {
        this.username = username;
        this.score = score;
        this.teamId = teamId;
    }

    public String getUsername() { return username; }
    public int getScore() { return score; }
    public String getTeamId() { return teamId; }

    @Override
    public String toString() {
        return username + ": " + score + " (" + teamId + ")";
    }
}
