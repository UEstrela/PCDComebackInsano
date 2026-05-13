package client;

import shared.*;
import model.Question;

import java.io.*;
import java.net.Socket;

public class ServerConnection {
    private Socket socket;
    private ObjectInputStream in;
    private ObjectOutputStream out;
    private ClientMessageHandlers messageHandlers;

    public ServerConnection(String host, int port, ClientMessageHandlers messageHandlers) throws IOException {
        socket = new Socket(host, port);
        out = new ObjectOutputStream(socket.getOutputStream());
        in = new ObjectInputStream(socket.getInputStream());

        // Use provided handlers
        this.messageHandlers = messageHandlers;
    }

    // Constructor for console clients without GUI handlers
    public ServerConnection(String host, int port) throws IOException {
        this(host, port, null);
    }

    public void sendJoin(String username, String teamId, String gameId) throws IOException {
        out.writeObject(new JoinMessage(username, teamId, gameId));
        out.flush();
    }

    public void sendAnswer(String username, int selectedOption) throws IOException {
        out.writeObject(new AnswerMessage(username, selectedOption));
        out.flush();
    }

    public void sendDisconnect() throws IOException {
        out.writeObject(new DisconnectMessage());
        out.flush();
    }

    public void startListening() {
        new Thread(() -> {
            try {
                while (true) {
                    Message message = (Message) in.readObject();
                    messageHandlers.dispatch(message);
                }
            } catch (Exception e) {
                System.out.println("Conexão fechada ou erro: " + e.getMessage());
            }
        }).start();
    }

    public void close() throws IOException {
        socket.close();
    }
}
