package shared;

import java.io.Serializable;

public class StartGameMessage extends Message implements Serializable {
    private static final long serialVersionUID = 1L;

    private int timer;

    public StartGameMessage(int timer) {
        super("START_GAME");
        this.timer = timer;
    }

    public int getTimer() { return timer; }
}
