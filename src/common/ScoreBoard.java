package common;
import java.io.Serializable;
import java.util.List;

public class ScoreBoard implements Serializable {
    private static final long serialVersionUID = 1L;
    private final String sessionId;
    private final List<PlayerScore> rankings;
    private final int currentRound;
    private final int totalRounds;

    public ScoreBoard(String sessionId, List<PlayerScore> rankings,
                      int currentRound, int totalRounds) {
        this.sessionId = sessionId;
        this.rankings = List.copyOf(rankings);
        this.currentRound = currentRound;
        this.totalRounds = totalRounds;
    }

    public String getSessionId()          { return sessionId; }
    public List<PlayerScore> getRankings(){ return rankings; }
    public int getCurrentRound()          { return currentRound; }
    public int getTotalRounds()           { return totalRounds; }
}