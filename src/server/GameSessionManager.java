package server;

import java.util.Map;
import java.util.HashMap;
import java.util.Random;

public class GameSessionManager {
    private static GameSessionManager instance;
    private final Map<String, GameSession> sessions = new HashMap<>();
    private final Map<String, String> usernameRegistry = new HashMap<>();
    private final Random random = new Random();
    private final ThreadPool pool = new ThreadPool(5);

    private GameSessionManager() {}

    public static synchronized GameSessionManager getInstance() {
        if (instance == null) {
            instance = new GameSessionManager();
        }
        return instance;
    }

    private int nextGameId = 1;

    public synchronized GameSession createSession(int numTeams, int playersPerTeam, int numQuestions) {
        String gameCode;
        do {
            gameCode = String.format("%d", nextGameId++);
        } while (sessions.containsKey(gameCode));

        GameSession session = new GameSession(gameCode, numTeams, playersPerTeam, numQuestions);
        sessions.put(gameCode, session);
        pool.submit(session);
        if (pool.getActiveTasks() >= 5 && !pool.isQueueEmpty()) {
            System.out.println("Max concurrent games reached, game " + gameCode + " queued.");
        }
        return session;
    }

    public synchronized GameSession getSession(String gameCode) {
        return sessions.get(gameCode);
    }

    public synchronized boolean isUsernameAvailable(String username) {
        return !usernameRegistry.containsKey(username);
    }

    public synchronized void registerUsername(String username, String gameCode) {
        usernameRegistry.put(username, gameCode);
    }

    public synchronized void unregisterUsername(String username) {
        usernameRegistry.remove(username);
    }

    public synchronized void removeSession(String gameCode) {
        GameSession session = sessions.remove(gameCode);
        if (session != null) {
            session.getPlayers().keySet().forEach(this::unregisterUsername);
        }
    }

    public synchronized Map<String, GameSession> getActiveSessions() {
        return new HashMap<>(sessions); // Return copy for safety
    }

    public ThreadPool getPool() {
        return pool;
    }
}
