package server.sync;

import java.util.Timer;
import java.util.TimerTask;

public class ModifiedCountdownLatch {
    private int count;
    private final int bonusFactor;
    private int bonusCount;
    private int answered = 0;

    public ModifiedCountdownLatch(int bonusFactor, int bonusCount, int waitPeriod, int count) {
        this.bonusFactor = bonusFactor;
        this.bonusCount = bonusCount;
        this.count = count;

        if (waitPeriod > 0) {
            new Timer(true).schedule(new TimerTask() {
                @Override
                public void run() {
                    synchronized (ModifiedCountdownLatch.this) {
                        ModifiedCountdownLatch.this.bonusCount = 0;
                    }
                }
            }, waitPeriod);
        }
    }

    public synchronized void await() throws InterruptedException {
        await(Long.MAX_VALUE);
    }

    public synchronized boolean await(long timeoutMillis) throws InterruptedException {
        long startTime = System.currentTimeMillis();
        while (count > 0) {
            long remaining = timeoutMillis - (System.currentTimeMillis() - startTime);
            if (remaining <= 0) {
                return false;
            }
            wait(remaining);
        }
        return true;
    }

    public synchronized int countdown() {
        answered++;
        int factor = 1;

        if (bonusCount > 0) {
            bonusCount--;
            factor = bonusFactor;
        }

        count--;
        if (count == 0) {
            notifyAll();
        }

        return factor;
    }

    public synchronized int getCount() {
        return count;
    }
}
