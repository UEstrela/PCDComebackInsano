package server;

import java.util.*;

public class ThreadPool {
    private final List<Thread> workers = new ArrayList<>();
    private final Queue<Runnable> taskQueue = new LinkedList<>();
    private final int numThreads;
    private volatile int activeTasks = 0;

    public ThreadPool(int numThreads) {
        this.numThreads = numThreads;
        for (int i = 0; i < numThreads; i++) {
            Thread worker = new Thread(() -> {
                while (true) {
                    Runnable task = getTask();
                    if (task != null) {
                        activeTasks++;
                        task.run();
                        activeTasks--;
                    }
                }
            });
            worker.start();
            workers.add(worker);
        }
    }

    private synchronized Runnable getTask() {
        while (taskQueue.isEmpty()) {
            try {
                wait();
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                return null;
            }
        }
        return taskQueue.poll();
    }

    public synchronized void submit(Runnable task) {
        taskQueue.add(task);
        notify();
    }

    public synchronized boolean isQueueEmpty() {
        return taskQueue.isEmpty();
    }

    public int getActiveTasks() {
        return activeTasks;
    }
}
