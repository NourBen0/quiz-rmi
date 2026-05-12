package server;

import common.IPlayerCallback;
import common.PlayerScore;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

public class PlayerSession {
    private final String playerId;
    private final String username;
    private final IPlayerCallback callback;
    private final PlayerScore score;
    private final Set<Integer> answered = ConcurrentHashMap.newKeySet();
    private final AtomicInteger failures = new AtomicInteger(0);
    private volatile boolean ejected = false;

    public PlayerSession(String playerId, String username, IPlayerCallback cb) {
        this.playerId = playerId; this.username = username;
        this.callback = cb; this.score = new PlayerScore(playerId, username);
    }

    public boolean hasAnswered(int idx)  { return answered.contains(idx); }
    public void markAnswered(int idx)    { answered.add(idx); }
    public int incrementFailures()       { return failures.incrementAndGet(); }
    public void resetFailures()          { failures.set(0); }
    public boolean isEjected()           { return ejected; }
    public void eject()                  { ejected = true; }

    public String getPlayerId()          { return playerId; }
    public String getUsername()          { return username; }
    public IPlayerCallback getCallback() { return callback; }
    public PlayerScore getScore()        { return score; }
}