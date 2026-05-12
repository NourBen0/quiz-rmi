package server;

import common.PlayerScore;
import java.io.*;
import java.nio.file.*;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.logging.Logger;

public class ScorePersistence {

    private static final Logger log = Logger.getLogger(ScorePersistence.class.getName());
    private static final Path DIR   = Path.of("data");
    private static final Path FILE  = DIR.resolve("scores.json");
    private static final Path BACKUP = DIR.resolve("scores_backup.json");

    public ScorePersistence() {
        try { Files.createDirectories(DIR); }
        catch (IOException e) { log.warning("Impossible de créer le dossier data/"); }
    }

    public synchronized void save(List<PlayerScore> scores) {
        try {
            if (Files.exists(FILE)) Files.copy(FILE, BACKUP,
                StandardCopyOption.REPLACE_EXISTING);

            StringBuilder sb = new StringBuilder("[\n");
            for (int i = 0; i < scores.size(); i++) {
                PlayerScore s = scores.get(i);
                sb.append("  {\n")
                  .append("    \"playerId\": \"").append(s.getPlayerId()).append("\",\n")
                  .append("    \"username\": \"").append(escape(s.getUsername())).append("\",\n")
                  .append("    \"score\": ").append(s.getScore()).append(",\n")
                  .append("    \"correctAnswers\": ").append(s.getCorrectAnswers()).append(",\n")
                  .append("    \"totalAnswered\": ").append(s.getTotalAnswered()).append(",\n")
                  .append("    \"accuracy\": ").append(String.format("%.2f", s.getAccuracy())).append(",\n")
                  .append("    \"avgResponseMs\": ").append(s.getAvgResponseMs()).append(",\n")
                  .append("    \"savedAt\": \"").append(LocalDateTime.now()
                      .format(DateTimeFormatter.ISO_LOCAL_DATE_TIME)).append("\"\n")
                  .append("  }").append(i < scores.size() - 1 ? "," : "").append("\n");
            }
            sb.append("]");
            Files.writeString(FILE, sb.toString());
            log.info("Scores sauvegardés : " + scores.size() + " entrées");
        } catch (IOException e) {
            log.severe("Erreur sauvegarde scores : " + e.getMessage());
        }
    }

    public synchronized List<Map<String, String>> load() {
        if (!Files.exists(FILE)) return new ArrayList<>();
        try {
            String json = Files.readString(FILE);
            return parseSimpleJsonArray(json);
        } catch (Exception e) {
            log.warning("Erreur lecture scores, tentative backup : " + e.getMessage());
            try {
                if (Files.exists(BACKUP))
                    return parseSimpleJsonArray(Files.readString(BACKUP));
            } catch (IOException ignored) {}
            return new ArrayList<>();
        }
    }

    private List<Map<String, String>> parseSimpleJsonArray(String json) {
        List<Map<String, String>> result = new ArrayList<>();
        String[] objects = json.split("\\{");
        for (String obj : objects) {
            if (!obj.contains("username")) continue;
            Map<String, String> map = new LinkedHashMap<>();
            for (String line : obj.split("\n")) {
                line = line.trim().replaceAll("[,{}\\[\\]]", "");
                if (line.contains(":")) {
                    String[] parts = line.split(":", 2);
                    String key = parts[0].trim().replace("\"", "");
                    String val = parts[1].trim().replace("\"", "");
                    map.put(key, val);
                }
            }
            if (!map.isEmpty()) result.add(map);
        }
        return result;
    }

    private String escape(String s) {
        return s.replace("\\", "\\\\").replace("\"", "\\\"");
    }
}