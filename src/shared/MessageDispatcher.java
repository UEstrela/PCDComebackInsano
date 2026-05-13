package shared;

import java.util.HashMap;
import java.util.Map;

public class MessageDispatcher<C> {
    private final Map<Class<? extends Message>, MessageHandler<?, C>> handlers = new HashMap<>();

    public <T extends Message> void register(Class<T> type, MessageHandler<T, C> handler) {
        handlers.put(type, handler);
    }

    @SuppressWarnings("unchecked")
    public void dispatch(Message message, C context) {
        MessageHandler<Message, C> handler = (MessageHandler<Message, C>) handlers.get(message.getClass());

        if (handler != null) {
            handler.handle(message, context);
        } else {
            System.err.println("No handler found for: " + message.getClass().getSimpleName());
        }
    }
}