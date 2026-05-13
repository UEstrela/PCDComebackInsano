package shared;

import java.io.Serializable;
import java.util.List;

public class GameOverMessage extends Message implements Serializable {
    private static final long serialVersionUID = 1L;

    private List<PlayerScore> finalScores;
    private boolean earlyTermination;

    public GameOverMessage(List<PlayerScore> finalScores) {
        this(finalScores, false);
    }

    public GameOverMessage(List<PlayerScore> finalScores, boolean earlyTermination) {
        super("GAME_OVER");
        this.finalScores = finalScores;
        this.earlyTermination = earlyTermination;
    }

    public List<PlayerScore> getFinalScores() { return finalScores; }
    public boolean isEarlyTermination() { return earlyTermination; }
}
