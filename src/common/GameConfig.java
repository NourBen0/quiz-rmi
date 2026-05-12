package common;
import java.io.Serializable;

public class GameConfig implements Serializable {
    private static final long serialVersionUID = 1L;
    private final int maxPlayers;
    private final int questionsPerRound;
    private final int secondsPerQuestion;
    private final String category;
    private final Question.Difficulty difficulty;
    private final boolean adaptiveDifficulty;

    public GameConfig(int maxPlayers, int questionsPerRound, int secondsPerQuestion,
                      String category, Question.Difficulty difficulty, boolean adaptive) {
        this.maxPlayers = maxPlayers; this.questionsPerRound = questionsPerRound;
        this.secondsPerQuestion = secondsPerQuestion; this.category = category;
        this.difficulty = difficulty; this.adaptiveDifficulty = adaptive;
    }

    public static GameConfig defaultConfig() {
        return new GameConfig(4, 10, 20, "ALL", Question.Difficulty.MEDIUM, true);
    }

    public int getMaxPlayers()         { return maxPlayers; }
    public int getQuestionsPerRound()  { return questionsPerRound; }
    public int getSecondsPerQuestion() { return secondsPerQuestion; }
    public String getCategory()        { return category; }
    public Question.Difficulty getDifficulty() { return difficulty; }
    public boolean isAdaptiveDifficulty() { return adaptiveDifficulty; }
}