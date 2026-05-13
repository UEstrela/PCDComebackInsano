package shared;

import model.Question;
import java.io.Serializable;
import java.util.List;

public class QuestionMessage extends Message implements Serializable {
    private static final long serialVersionUID = 1L;

    private Question question;
    private int timer;

    public QuestionMessage(Question question, int timer) {
        super("QUESTION");
        this.question = question;
        this.timer = timer;
    }

    public Question getQuestion() { return question; }
    public int getTimer() { return timer; }
}
