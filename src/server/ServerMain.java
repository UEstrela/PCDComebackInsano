package server;

import java.io.IOException;
import java.net.ServerSocket;
import java.net.Socket;

public class ServerMain {
    public static void main(String[] args) {
        GameSessionManager sessionManager = GameSessionManager.getInstance();

        // Start console thread for game management
        ServerConsoleThread consoleThread = new ServerConsoleThread(sessionManager);
        consoleThread.start();

        try (ServerSocket serverSocket = new ServerSocket(12345)) {
            System.out.println("Server started on port 12345. Waiting for connections...");
            while (true) {
                Socket clientSocket = serverSocket.accept();
                System.out.println("New client connected: " + clientSocket.getInetAddress());
                new ClientThread(clientSocket, sessionManager).start();
            }
        } catch (IOException e) {
            e.printStackTrace();
        }
    }
}
