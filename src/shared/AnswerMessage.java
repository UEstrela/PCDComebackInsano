package shared;

import java.io.Serializable;

public class AnswerMessage extends Message implements Serializable {
    private String username;
    private int selectedOption;
    private long timestamp;

    public AnswerMessage(String username, int selectedOption) {
        super("ANSWER");
        this.username = username;
        this.selectedOption = selectedOption;
        this.timestamp = System.currentTimeMillis();
    }

    public String getUsername() { return username; }
    public int getSelectedOption() { return selectedOption; }
    public long getTimestamp() { return timestamp; }
}
