package server;

import common.*;
import java.rmi.RemoteException;
import java.rmi.server.UnicastRemoteObject;
import java.util.*;
import java.util.concurrent.*;
import java.util.logging.Logger;

public class QuizServerImpl extends UnicastRemoteObject implements IQuizServer {

    private static final Logger log = Logger.getLogger(QuizServerImpl.class.getName());

    private final String serverId;
    private final QuestionEngine qEngine = new QuestionEngine();
    private final ScorePersistence persistence = new ScorePersistence();
    private final Map<String, GameSession> rooms = new ConcurrentHashMap<>();
    private final Map<String, String>      playerRoom = new ConcurrentHashMap<>();
    private final Map<String, String>      playerNames = new ConcurrentHashMap<>();
    private final Map<String, IPlayerCallback> callbacks = new ConcurrentHashMap<>();
    private final ScheduledExecutorService janitor =
        Executors.newSingleThreadScheduledExecutor();
    private IStateReplicator replicator;
    private ILoadBalancer loadBalancer;

    public QuizServerImpl(String serverId) throws RemoteException {
        super();
        this.serverId = serverId;
        startJanitor();
        Runtime.getRuntime().addShutdownHook(new Thread(this::shutdown));
        log.info("QuizServer [" + serverId + "] initialisé");
    }

    public void setReplicator(IStateReplicator r) { this.replicator = r; }
    public void setLoadBalancer(ILoadBalancer lb)  { this.loadBalancer = lb; }

    // ── Enregistrement ──────────────────────────────────────────────────────
    @Override
    public String registerPlayer(String username, String token,
                                  IPlayerCallback callback) throws RemoteException {
        if (loadBalancer != null) {
            try {
                if (!loadBalancer.validateToken(token, username))
                    throw new RemoteException("Token invalide pour : " + username);
            } catch (RemoteException e) {
                log.warning("Impossible de valider le token (LB indisponible) — mode dégradé");
            }
        }
        String pid = UUID.randomUUID().toString().substring(0, 8).toUpperCase();
        callbacks.put(pid, callback);
        playerNames.put(pid, username);
        log.info("Joueur enregistré : " + username + " [" + pid + "]");
        return pid;
    }

    // ── Création de salle ───────────────────────────────────────────────────
    @Override
    public String createRoom(String playerId, GameConfig config) throws RemoteException {
        requireRegistered(playerId);
        String roomId = "ROOM-" + UUID.randomUUID().toString().substring(0, 6).toUpperCase();
        List<Question> questions = config.isAdaptiveDifficulty()
            ? qEngine.generateAdaptive(config.getQuestionsPerRound())
            : qEngine.generate(config.getCategory(), config.getDifficulty(),
                               config.getQuestionsPerRound());
        GameSession session = new GameSession(roomId, config, questions);
        if (replicator != null) session.setReplicator(replicator);
        rooms.put(roomId, session);
        log.info("Salle créée : " + roomId + " par " + playerNames.get(playerId));
        return roomId;
    }

    // ── Rejoindre une salle ─────────────────────────────────────────────────
    @Override
    public void joinRoom(String roomId, String playerId) throws RemoteException {
        requireRegistered(playerId);
        GameSession session = requireRoom(roomId);
        IPlayerCallback cb = callbacks.get(playerId);
        String username = playerNames.get(playerId);
        try {
            session.addPlayer(playerId, username, cb);
            playerRoom.put(playerId, roomId);
        } catch (IllegalStateException e) {
            throw new RemoteException(e.getMessage());
        }
    }

    // ── Démarrage manuel ────────────────────────────────────────────────────
    @Override
    public void startRoom(String roomId, String playerId) throws RemoteException {
        GameSession session = requireRoom(roomId);
        if (!session.startGame())
            throw new RemoteException("Impossible de démarrer (déjà en cours ou terminé)");
    }

    // ── Soumettre une réponse ───────────────────────────────────────────────
    @Override
    public void submitAnswer(String playerId, int answerIdx) throws RemoteException {
        String roomId = playerRoom.get(playerId);
        if (roomId == null) throw new RemoteException("Joueur hors session : " + playerId);
        GameSession session = rooms.get(roomId);
        if (session == null) throw new RemoteException("Session introuvable : " + roomId);
        session.submitAnswer(playerId, answerIdx);
    }

    // ── Départ ──────────────────────────────────────────────────────────────
    @Override
    public void leaveGame(String playerId) throws RemoteException {
        String roomId = playerRoom.remove(playerId);
        if (roomId != null) {
            GameSession s = rooms.get(roomId);
            if (s != null) s.removePlayer(playerId);
        }
        IPlayerCallback cb = callbacks.remove(playerId);
        playerNames.remove(playerId);
        if (cb != null) {
            try { UnicastRemoteObject.unexportObject(cb, true); }
            catch (Exception ignored) {}
        }
        log.info("Joueur déconnecté : " + playerId);
    }

    // ── Chat ────────────────────────────────────────────────────────────────
    @Override
    public void sendChatMessage(String playerId, String message) throws RemoteException {
        String roomId = playerRoom.get(playerId);
        if (roomId == null) return;
        GameSession s = rooms.get(roomId);
        if (s != null) s.broadcastChat(playerId, message);
    }

    // ── Leaderboard ─────────────────────────────────────────────────────────
    @Override
    public ScoreBoard getLeaderboard() throws RemoteException {
        List<Map<String, String>> data = persistence.load();
        List<PlayerScore> scores = new ArrayList<>();
        for (Map<String, String> entry : data) {
            PlayerScore ps = new PlayerScore(
                entry.getOrDefault("playerId", "?"),
                entry.getOrDefault("username", "?"));
            try {
                int s = Integer.parseInt(entry.getOrDefault("score", "0"));
                ps.addScore(s);
            } catch (NumberFormatException ignored) {}
            scores.add(ps);
        }
        scores.sort(Comparator.comparingInt(PlayerScore::getScore).reversed());
        List<PlayerScore> top = new ArrayList<>();
        for (int i = 0; i < Math.min(10, scores.size()); i++) {
            top.add(scores.get(i));
        }
        return new ScoreBoard("GLOBAL", top, 0, 0);
    }

    // ── Salles disponibles ──────────────────────────────────────────────────
    @Override
    public List<String> getAvailableRooms() throws RemoteException {
        List<String> result = new ArrayList<>();
        for (Map.Entry<String, GameSession> e : rooms.entrySet()) {
            GameSession session = e.getValue();
            if (session.getState() == GameSession.State.WAITING
                    && session.getPlayerCount() < session.getMaxPlayers()) {
                result.add(e.getKey() + " [" + session.getPlayerCount()
                    + "/" + session.getMaxPlayers() + " joueurs]");
            }
        }
        return result;
    }

    // ── Info serveur ─────────────────────────────────────────────────────────
    @Override
    public ServerInfo getServerInfo() throws RemoteException {
        ServerInfo info = new ServerInfo(serverId, "localhost", 1099);
        info.setActiveConnections(callbacks.size());
        double cpu = (double) Runtime.getRuntime().totalMemory()
                   / Runtime.getRuntime().maxMemory() * 100;
        info.setCpuLoad(cpu);
        return info;
    }

    // ── Nettoyage + persistance ──────────────────────────────────────────────
    private void startJanitor() {
        janitor.scheduleAtFixedRate(() -> {
            // Supprimer salles terminées
            rooms.entrySet().removeIf(e ->
                e.getValue().getState() == GameSession.State.FINISHED);

            // Collecter et persister les scores des parties terminées
            List<PlayerScore> allScores = new ArrayList<>();
            for (Map.Entry<String, GameSession> entry : rooms.entrySet()) {
                GameSession s = entry.getValue();
                if (s.getState() == GameSession.State.FINISHED) {
                    // Les scores sont gérés dans GameSession
                }
            }
            if (!allScores.isEmpty()) {
                persistence.save(allScores);
            }

        }, 3, 3, TimeUnit.MINUTES);
    }

    // ── Shutdown propre ──────────────────────────────────────────────────────
    private void shutdown() {
        log.info("Arrêt propre du serveur " + serverId);
        for (IPlayerCallback cb : callbacks.values()) {
            try { UnicastRemoteObject.unexportObject(cb, true); }
            catch (Exception ignored) {}
        }
        janitor.shutdownNow();
        log.info("Serveur " + serverId + " arrêté proprement.");
    }

    // ── Guards ───────────────────────────────────────────────────────────────
    private void requireRegistered(String pid) throws RemoteException {
        if (!callbacks.containsKey(pid))
            throw new RemoteException("Joueur non enregistré : " + pid);
    }

    private GameSession requireRoom(String roomId) throws RemoteException {
        GameSession s = rooms.get(roomId);
        if (s == null) throw new RemoteException("Salle introuvable : " + roomId);
        return s;
    }
}