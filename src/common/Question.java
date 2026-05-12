package common;
import java.io.Serializable;
import java.util.List;

public class Question implements Serializable {
    private static final long serialVersionUID = 1L;

    public enum Difficulty { EASY, MEDIUM, HARD }

    private final String id;
    private final String text;
    private final List<String> choices;
    private final int correctIndex;
    private final int points;
    private final String category;
    private final Difficulty difficulty;

    public Question(String id, String text, List<String> choices,
                    int correctIndex, int points, String category, Difficulty difficulty) {
        this.id = id;
        this.text = text;
        this.choices = List.copyOf(choices);
        this.correctIndex = correctIndex;
        this.points = points;
        this.category = category;
        this.difficulty = difficulty;
    }

    public boolean isCorrect(int idx) { return idx == correctIndex; }
    public int getCorrectIndex()      { return correctIndex; }
    public String getId()             { return id; }
    public String getText()           { return text; }
    public List<String> getChoices()  { return choices; }
    public int getPoints()            { return points; }
    public String getCategory()       { return category; }
    public Difficulty getDifficulty() { return difficulty; }
}