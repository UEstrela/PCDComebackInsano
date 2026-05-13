package server;

import shared.*;
import java.io.IOException;
import java.io.ObjectOutputStream;
import java.net.Socket;

public class ClientConnection {
    private ObjectOutputStream out;
    private Socket socket;
    private boolean running = true; // Control flag to break the loop
    private String username;
    private String gameId;

    public ClientConnection(Socket socket, ObjectOutputStream out) {
        this.socket = socket;
        this.out = out;
    }

    // Helper to send messages back to client
    public void send(Message message) {
        try {
            out.writeObject(message);
            out.flush();
        } catch (IOException e) {
            e.printStackTrace();
            this.disconnect();
        }
    }

    // Logic to close the connection
    public void disconnect() {
        this.running = false;
        try {
            socket.close();
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    public boolean isRunning() {
        return running;
    }

    public String getUsername() {
        return username;
    }

    public void setUsername(String username) {
        this.username = username;
    }

    public String getGameId() {
        return gameId;
    }

    public void setGameId(String gameId) {
        this.gameId = gameId;
    }
}
