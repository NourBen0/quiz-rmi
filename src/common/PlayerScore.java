package common;
import java.io.Serializable;

public class PlayerScore implements Serializable, Comparable<PlayerScore> {
    private static final long serialVersionUID = 1L;

    private final String playerId;
    private final String username;
    private int score;
    private int correctAnswers;
    private int totalAnswered;
    private long totalResponseMs;

    public PlayerScore(String playerId, String username) {
        this.playerId = playerId;
        this.username = username;
    }

    public void addScore(int pts) { score += pts; }

    public void recordAnswer(boolean correct, long ms) {
        totalAnswered++;
        totalResponseMs += ms;
        if (correct) correctAnswers++;
    }

    @Override
    public int compareTo(PlayerScore o) {
        int c = Integer.compare(o.score, this.score);
        if (c != 0) return c;
        return Long.compare(this.getAvgResponseMs(), o.getAvgResponseMs());
    }

    public String getPlayerId()      { return playerId; }
    public String getUsername()      { return username; }
    public int getScore()            { return score; }
    public int getCorrectAnswers()   { return correctAnswers; }
    public int getTotalAnswered()    { return totalAnswered; }
    public long getAvgResponseMs()   { return totalAnswered == 0 ? 0 : totalResponseMs / totalAnswered; }
    public double getAccuracy() {
        return totalAnswered == 0 ? 0.0 : (double) correctAnswers / totalAnswered * 100.0;
    }
}