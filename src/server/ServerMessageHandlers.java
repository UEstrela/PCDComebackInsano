package server;

import shared.*;
import server.handlers.*;

public class ServerMessageHandlers {
    private final MessageDispatcher<ClientConnection> dispatcher = new MessageDispatcher<>();
    private final JoinHandler joinHandler;
    private final AnswerHandler answerHandler;
    private final DisconnectHandler disconnectHandler;

    public ServerMessageHandlers(GameSessionManager sessionManager) {
        this.joinHandler = new JoinHandler(sessionManager);
        this.answerHandler = new AnswerHandler(sessionManager);
        this.disconnectHandler = new DisconnectHandler(sessionManager);

        // Register handlers
        dispatcher.register(JoinMessage.class, (msg, ctx) -> joinHandler.handle(msg, ctx));
        dispatcher.register(AnswerMessage.class, (msg, ctx) -> answerHandler.handle(msg, ctx));
        dispatcher.register(DisconnectMessage.class, (msg, ctx) -> disconnectHandler.handle(msg, ctx));
    }

    public void dispatch(Message message, ClientConnection context) {
        dispatcher.dispatch(message, context);
    }
}
