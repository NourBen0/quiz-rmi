package server;

import common.Question;
import common.Question.Difficulty;

import java.util.*;
import java.util.concurrent.ThreadLocalRandom;
import java.util.stream.Collectors;

public class QuestionEngine {

    private final List<Question> bank = new ArrayList<>();

    public QuestionEngine() { loadAll(); }

    private void add(String text, List<String> ch, int correct, int pts,
                     String cat, Difficulty diff) {
        bank.add(new Question(UUID.randomUUID().toString().substring(0,8),
            text, ch, correct, pts, cat, diff));
    }

    private void loadAll() {
        add("Formule chimique de l'eau ?",
            List.of("CO2","H2O","NaCl","O3"), 1, 100, "SCIENCES", Difficulty.EASY);
        add("Planètes dans notre système solaire ?",
            List.of("7","8","9","10"), 1, 100, "SCIENCES", Difficulty.EASY);
        add("Vitesse de la lumière (km/s) ?",
            List.of("150 000","300 000","450 000","600 000"), 1, 200, "SCIENCES", Difficulty.MEDIUM);
        add("Numéro atomique de l'or ?",
            List.of("47","79","82","92"), 1, 300, "SCIENCES", Difficulty.HARD);
        add("F = ma est la loi de ?",
            List.of("Gravitation","2e Newton","Coulomb","Faraday"), 1, 200, "SCIENCES", Difficulty.MEDIUM);
        add("Symbole chimique du fer ?",
            List.of("Fe","Fr","Fn","Fi"), 0, 150, "SCIENCES", Difficulty.EASY);
        add("Quelle particule porte la charge négative ?",
            List.of("Proton","Neutron","Électron","Positron"), 2, 100, "SCIENCES", Difficulty.EASY);
        add("Température de fusion de la glace (°C) ?",
            List.of("-10","0","10","100"), 1, 100, "SCIENCES", Difficulty.EASY);
        add("Quelle loi relie tension, intensité, résistance ?",
            List.of("Faraday","Ohm","Ampère","Kirchhoff"), 1, 200, "SCIENCES", Difficulty.MEDIUM);
        add("Constante de Planck (ordre de grandeur) ?",
            List.of("10^-34","10^-24","10^-14","10^-44"), 0, 400, "SCIENCES", Difficulty.HARD);

        add("Que signifie CPU ?",
            List.of("Central Processing Unit","Computer Power Unit",
                    "Core Processing Unit","Central Power Unit"), 0, 100, "INFO", Difficulty.EASY);
        add("Port utilisé par HTTPS ?",
            List.of("80","443","8080","22"), 1, 150, "INFO", Difficulty.EASY);
        add("RMI signifie ?",
            List.of("Remote Method Invocation","Runtime Module Interface",
                    "Remote Module Init","Runtime Method Index"), 0, 200, "INFO", Difficulty.MEDIUM);
        add("Complexité moyenne de QuickSort ?",
            List.of("O(n²)","O(n log n)","O(n)","O(log n)"), 1, 250, "INFO", Difficulty.MEDIUM);
        add("Patron de conception utilisé pour les callbacks RMI ?",
            List.of("Singleton","Observer","Factory","Decorator"), 1, 300, "INFO", Difficulty.HARD);
        add("Que fait le garbage collector en Java ?",
            List.of("Compile le code","Libère la mémoire inutilisée",
                    "Chiffre les données","Compresse les fichiers"), 1, 150, "INFO", Difficulty.EASY);
        add("Quel protocole garantit la fiabilité des transmissions TCP ?",
            List.of("ACK / NACK","FTP","UDP","ICMP"), 0, 250, "INFO", Difficulty.MEDIUM);
        add("Que signifie ORM ?",
            List.of("Object Relational Mapping","Open Runtime Model",
                    "Object Remote Method","Open Resource Manager"), 0, 200, "INFO", Difficulty.MEDIUM);
        add("Quel algorithme de hachage produit 256 bits ?",
            List.of("MD5","SHA-1","SHA-256","CRC32"), 2, 300, "INFO", Difficulty.HARD);
        add("Quel est le port par défaut de RMI Registry ?",
            List.of("8080","3000","1099","4040"), 2, 350, "INFO", Difficulty.HARD);

        add("Capitale de la France ?",
            List.of("Lyon","Marseille","Paris","Bordeaux"), 2, 100, "CULTURE", Difficulty.EASY);
        add("Année de la Révolution française ?",
            List.of("1776","1789","1799","1815"), 1, 150, "CULTURE", Difficulty.EASY);
        add("Auteur de la Joconde ?",
            List.of("Michel-Ange","Raphaël","Léonard de Vinci","Botticelli"), 2, 150, "CULTURE", Difficulty.EASY);
        add("Vainqueur Coupe du Monde 2018 ?",
            List.of("Brésil","Allemagne","France","Argentine"), 2, 200, "CULTURE", Difficulty.MEDIUM);
        add("Hauteur Tour Eiffel (m) ?",
            List.of("324","300","350","298"), 0, 250, "CULTURE", Difficulty.MEDIUM);
        add("Qui a écrit '1984' ?",
            List.of("Huxley","Orwell","Kafka","Camus"), 1, 200, "CULTURE", Difficulty.MEDIUM);
        add("Langue la plus parlée au monde ?",
            List.of("Anglais","Hindi","Mandarin","Espagnol"), 2, 250, "CULTURE", Difficulty.MEDIUM);
        add("Sur quel continent se trouve l'Égypte ?",
            List.of("Asie","Europe","Afrique","Amérique"), 2, 100, "CULTURE", Difficulty.EASY);
        add("Monnaie du Japon ?",
            List.of("Won","Yuan","Yen","Ringgit"), 2, 150, "CULTURE", Difficulty.EASY);
        add("Nombre d'os dans le corps humain adulte ?",
            List.of("186","206","226","256"), 1, 300, "CULTURE", Difficulty.HARD);
    }

    public List<Question> generate(String category, Difficulty diff, int count) {
        var pool = bank.stream()
            .filter(q -> "ALL".equals(category) || q.getCategory().equals(category))
            .filter(q -> q.getDifficulty() == diff)
            .collect(Collectors.toCollection(ArrayList::new));
        Collections.shuffle(pool, ThreadLocalRandom.current());
        return pool.stream().limit(count).toList();
    }

    public List<Question> generateAdaptive(int count) {
        int easy   = count / 3;
        int hard   = count / 3;
        int medium = count - easy - hard;
        List<Question> result = new ArrayList<>();
        result.addAll(generate("ALL", Difficulty.EASY,   easy));
        result.addAll(generate("ALL", Difficulty.MEDIUM, medium));
        result.addAll(generate("ALL", Difficulty.HARD,   hard));
        Collections.shuffle(result, ThreadLocalRandom.current());
        return result;
    }

    public Difficulty recommendDifficulty(int currentScore, int questionsAnswered) {
        if (questionsAnswered == 0) return Difficulty.EASY;
        double avg = (double) currentScore / questionsAnswered;
        if (avg > 250) return Difficulty.HARD;
        if (avg > 150) return Difficulty.MEDIUM;
        return Difficulty.EASY;
    }
}