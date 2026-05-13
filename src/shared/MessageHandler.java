package shared;
public interface MessageHandler<T extends Message, C> {
    void handle(T message, C context);
}
