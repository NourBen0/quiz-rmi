package client;

import common.*;
import java.rmi.Naming;
import java.rmi.server.UnicastRemoteObject;
import javax.swing.*;
import java.util.List;

public class QuizClient {

    private static final String LB_URL = "rmi://localhost:1098/LoadBalancer";
    private static IQuizServer server;
    private static String playerId;
    private static String currentRoomId;
    private static PlayerCallbackImpl callback;
    private static QuizSwingUI ui;

    public static void main(String[] args) throws Exception {
        // Demander le pseudo
        String username = JOptionPane.showInputDialog(null,
            "Entrez votre pseudo :", "Quiz RMI", JOptionPane.QUESTION_MESSAGE);
        if (username == null || username.isBlank()) username = "Joueur" + (int)(Math.random()*1000);
        final String finalName = username.trim();

        ui = new QuizSwingUI();
        ui.setMyUsername(finalName);

        // Connexion
        try {
            ILoadBalancer lb = (ILoadBalancer) Naming.lookup(LB_URL);
            String token = lb.generateToken(finalName);
            ServerInfo best = lb.getBestServer();
            server = (IQuizServer) Naming.lookup(best.getRmiUrl());

            callback = new PlayerCallbackImpl(ui);
            playerId = server.registerPlayer(finalName, token, callback);

            ui.setAnswerHandler(QuizClient::handleAnswer);
            ui.setChatHandler(QuizClient::handleChat);
            ui.addMenuListener(QuizClient::handleMenuAction);

            // Shutdown hook — nettoyage propre
            Runtime.getRuntime().addShutdownHook(new Thread(() -> {
                try {
                    if (server != null && playerId != null)
                        server.leaveGame(playerId);
                    if (callback != null)
                        UnicastRemoteObject.unexportObject(callback, true);
                } catch (Exception ignored) {}
            }));

            ui.appendToLobby("Connecté au serveur : " + best.getServerId());
            ui.appendToLobby("Joueur : " + finalName + " [" + playerId + "]");
            ui.appendToLobby("Prêt ! Créez ou rejoignez une salle.");

        } catch (Exception e) {
            JOptionPane.showMessageDialog(null,
                "Erreur de connexion : " + e.getMessage(), "Erreur", JOptionPane.ERROR_MESSAGE);
            System.exit(1);
        }
    }

    private static void handleMenuAction(java.awt.event.ActionEvent e) {
        switch (e.getActionCommand()) {
            case "CREATE"      -> createRoom();
            case "JOIN"        -> joinRoom();
            case "LEADERBOARD" -> showLeaderboard();
            case "START"       -> startRoom();
        }
    }

    private static void createRoom() {
        try {
            GameConfig config = GameConfig.defaultConfig();
            currentRoomId = server.createRoom(playerId, config);
            server.joinRoom(currentRoomId, playerId);
            ui.appendToLobby("Salle créée : " + currentRoomId);
            ui.appendToLobby("En attente de joueurs... (max " +
                config.getMaxPlayers() + ")");
            ui.showPanel("LOBBY");
        } catch (Exception ex) {
            showError("Erreur création salle : " + ex.getMessage());
        }
    }

    private static void joinRoom() {
        try {
            List<String> rooms = server.getAvailableRooms();
            if (rooms.isEmpty()) {
                JOptionPane.showMessageDialog(null, "Aucune salle disponible.",
                    "Info", JOptionPane.INFORMATION_MESSAGE);
                return;
            }
            String[] options = rooms.toArray(new String[0]);
            String choice = (String) JOptionPane.showInputDialog(null,
                "Choisissez une salle :", "Rejoindre",
                JOptionPane.QUESTION_MESSAGE, null, options, options[0]);
            if (choice == null) return;
            currentRoomId = choice.split(" ")[0];
            server.joinRoom(currentRoomId, playerId);
            ui.appendToLobby("Rejoint : " + currentRoomId);
            ui.showPanel("LOBBY");
        } catch (Exception ex) {
            showError("Erreur : " + ex.getMessage());
        }
    }

    private static void startRoom() {
        try {
            if (currentRoomId == null) return;
            server.startRoom(currentRoomId, playerId);
        } catch (Exception ex) {
            showError("Erreur démarrage : " + ex.getMessage());
        }
    }

    private static void showLeaderboard() {
        try {
            ScoreBoard sb = server.getLeaderboard();
            StringBuilder sb2 = new StringBuilder("=== CLASSEMENT GLOBAL ===\n\n");
            String[] medals = {"🥇","🥈","🥉"};
            List<PlayerScore> r = sb.getRankings();
            for (int i = 0; i < r.size(); i++) {
                PlayerScore ps = r.get(i);
                String m = i < 3 ? medals[i] : (i+1) + ".";
                sb2.append(String.format("%s  %-20s %6d pts  %.0f%%%n",
                    m, ps.getUsername(), ps.getScore(), ps.getAccuracy()));
            }
            if (r.isEmpty()) sb2.append("Aucun score enregistré.");
            JOptionPane.showMessageDialog(null, sb2.toString(),
                "Leaderboard", JOptionPane.PLAIN_MESSAGE);
        } catch (Exception ex) {
            showError("Erreur leaderboard : " + ex.getMessage());
        }
    }

    private static void handleAnswer(int idx) {
        try {
            server.submitAnswer(playerId, idx);
        } catch (Exception ex) {
            showError("Erreur réponse : " + ex.getMessage());
        }
    }

    private static void handleChat(String message) {
        try {
            server.sendChatMessage(playerId, message);
        } catch (Exception ex) {
            System.err.println("Erreur chat : " + ex.getMessage());
        }
    }

    private static void showError(String msg) {
        SwingUtilities.invokeLater(() ->
            JOptionPane.showMessageDialog(null, msg, "Erreur", JOptionPane.ERROR_MESSAGE));
    }
}