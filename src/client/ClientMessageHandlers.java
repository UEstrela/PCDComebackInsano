package client;

import shared.*;

import javax.swing.*;
import java.awt.*;
import java.util.List;

public class ClientMessageHandlers {
    private final MessageDispatcher<GUIClient> dispatcher = new MessageDispatcher<>();
    private final GUIClient guiClient;

    public ClientMessageHandlers(GUIClient guiClient) {
        this.guiClient = guiClient;

        // Register handlers for incoming messages
        dispatcher.register(StartGameMessage.class, this::handleStartGame);
        dispatcher.register(QuestionMessage.class, this::handleQuestion);
        dispatcher.register(ScoreboardMessage.class, this::handleScoreboard);
        dispatcher.register(GameOverMessage.class, this::handleGameOver);
        dispatcher.register(ErrorMessage.class, this::handleError);
        dispatcher.register(WelcomeMessage.class, this::handleWelcome);
    }

    public void dispatch(Message message) {
        dispatcher.dispatch(message, guiClient);
    }

    private void handleStartGame(StartGameMessage msg, GUIClient gui) {
        gui.handleStartGame(msg.getTimer());
    }

    private void handleQuestion(QuestionMessage msg, GUIClient gui) {
        gui.handleQuestion(msg.getQuestion(), msg.getTimer());
    }

    private void handleScoreboard(ScoreboardMessage msg, GUIClient gui) {
        gui.handleScoreboard(msg.getScores());
    }

    private void handleGameOver(GameOverMessage msg, GUIClient gui) {
        gui.handleGameOver(msg);
    }

    private void handleError(ErrorMessage msg, GUIClient gui) {
        gui.handleError(msg.getMessage());
    }

    private void handleWelcome(WelcomeMessage msg, GUIClient gui) {
        gui.handleWelcome(msg.getMessage());
    }
}
