package shared;

import java.io.Serializable;
import java.util.List;

public class ScoreboardMessage extends Message implements Serializable {
    private static final long serialVersionUID = 1L;

    private List<PlayerScore> scores;

    public ScoreboardMessage(List<PlayerScore> scores) {
        super("SCOREBOARD");
        this.scores = scores;
    }

    public List<PlayerScore> getScores() { return scores; }
}
