package server.sync;

import model.Question;
import java.util.Map;
import java.util.HashMap;

public class CustomTeamBarrier {
    private final int parties;
    private final BarrierAction barrierAction;
    private final Question question;

    private int awaiting = 0;
    private int correctCount = 0;
    private int respondedCount = 0;
    private boolean barrierBroken = false;
    private int computedScore = 0;
    private boolean timeoutOccurred = false;
    private final Map<String, Boolean> playerCorrectness = new HashMap<>();

    public CustomTeamBarrier(int parties, BarrierAction barrierAction, Question question) {
        this.parties = parties;
        this.barrierAction = barrierAction;
        this.question = question;
    }

    public Question getQuestion() {
        return question;
    }

    public synchronized void submit(boolean isCorrect, String username) {
        playerCorrectness.put(username, isCorrect);
        awaiting++;
        if (isCorrect) correctCount++;
        respondedCount++;

        if (awaiting == parties) {
            breakBarrier();
        }
    }

    public synchronized int await() throws InterruptedException {
        long remainingTime = 30000; // 30 seconds timeout in milliseconds
        long startTime = System.currentTimeMillis();
        while (!barrierBroken && remainingTime > 0) {
            long elapsed = System.currentTimeMillis() - startTime;
            remainingTime = 30000 - elapsed;
            if (remainingTime <= 0) {
                timeoutOccurred = true;
                breakBarrier();
                break;
            }
            wait(remainingTime);
        }

        awaiting--;

        return computedScore;
    }

    private void breakBarrier() {
        if (!barrierBroken) {
            computedScore = barrierAction.run(this);
            barrierBroken = true;
            notifyAll();
        }
    }

    public int getCorrectCount() {
        return correctCount;
    }

    public int getParties() {
        return parties;
    }

    public Map<String, Boolean> getPlayerCorrectness() {
        return playerCorrectness;
    }

    private void reset() {
        awaiting = 0;
        correctCount = 0;
        respondedCount = 0;
        barrierBroken = false;
        computedScore = 0;
        timeoutOccurred = false;
        playerCorrectness.clear();
    }

    public boolean isTimeoutOccurred() {
        return timeoutOccurred;
    }
}
