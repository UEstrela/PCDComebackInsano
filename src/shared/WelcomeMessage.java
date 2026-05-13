package shared;

import java.io.Serializable;

public class WelcomeMessage extends Message implements Serializable {
    private static final long serialVersionUID = 1L;

    private String message;

    public WelcomeMessage(String message) {
        super("WELCOME");
        this.message = message;
    }

    public String getMessage() { return message; }
}
