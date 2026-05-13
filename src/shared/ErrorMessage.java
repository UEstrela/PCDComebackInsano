package shared;

import java.io.Serializable;

public class ErrorMessage extends Message implements Serializable {
    private static final long serialVersionUID = 1L;

    private String message;

    public ErrorMessage(String message) {
        super("ERROR");
        this.message = message;
    }

    public String getMessage() { return message; }
}
