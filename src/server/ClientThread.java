package server;

import shared.*;
import server.handlers.*;

import java.io.*;
import java.net.Socket;

public class ClientThread extends Thread {
    private Socket socket;
    private GameSessionManager sessionManager;
    private ServerMessageHandlers messageHandlers;

    public ClientThread(Socket socket, GameSessionManager sessionManager) {
        this.socket = socket;
        this.sessionManager = sessionManager;

        // Initialize handlers
        this.messageHandlers = new ServerMessageHandlers(sessionManager);
    }

    @Override
    public void run() {
        try (
                ObjectOutputStream out = new ObjectOutputStream(socket.getOutputStream());
                ObjectInputStream in = new ObjectInputStream(socket.getInputStream())
        ) {
            // Create the context wrapper
            ClientConnection connection = new ClientConnection(socket, out);

            // Main loop
            while (connection.isRunning()) {
                try {
                    // Read message
                    Message message = (Message) in.readObject();

                    // Dispatch message
                    messageHandlers.dispatch(message, connection);

                } catch (EOFException | java.net.SocketException e) {
                    // Client closed abruptly - handle as disconnect
                    System.out.println("Client disconnected abruptly");
                    messageHandlers.dispatch(new shared.DisconnectMessage(), connection);
                    break;
                }
            }
        } catch (IOException | ClassNotFoundException e) {
            e.printStackTrace();
        } finally {
            // Ensure socket is closed
            try {
                if (!socket.isClosed()) socket.close();
            } catch (IOException e) {
                e.printStackTrace();
            }
        }
    }


}
