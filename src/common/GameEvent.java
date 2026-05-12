package common;
import java.io.Serializable;
import java.time.Instant;

public class GameEvent implements Serializable {
    private static final long serialVersionUID = 1L;

    public enum Type {
        PLAYER_JOINED, PLAYER_LEFT, GAME_STARTED, GAME_PAUSED,
        CORRECT_ANSWER, WRONG_ANSWER, TIME_UP, ROUND_OVER,
        SERVER_FAILOVER, CHAT_MESSAGE, PLAYER_EJECTED, GAME_OVER
    }

    private final Type type;
    private final String message;
    private final String playerId;
    private final Instant timestamp;
    private final Object payload;

    public GameEvent(Type type, String message, String playerId, Object payload) {
        this.type = type; this.message = message;
        this.playerId = playerId; this.payload = payload;
        this.timestamp = Instant.now();
    }

    public Type getType()       { return type; }
    public String getMessage()  { return message; }
    public String getPlayerId() { return playerId; }
    public Instant getTimestamp(){ return timestamp; }
    public Object getPayload()  { return payload; }
}