package server;

import common.*;
import java.rmi.RemoteException;
import java.rmi.server.UnicastRemoteObject;
import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.*;
import java.util.logging.Logger;

public class GameSession {

    private static final Logger log = Logger.getLogger(GameSession.class.getName());
    private static final int MAX_CALLBACK_FAILURES = 3;

    public enum State { WAITING, IN_PROGRESS, FINISHED }

    private final String roomId;
    private final GameConfig config;
    private final Map<String, PlayerSession> players = new ConcurrentHashMap<>();
    private final List<Question> questions;
    private final AtomicReference<State> state = new AtomicReference<>(State.WAITING);
    private final AtomicInteger qIndex = new AtomicInteger(-1);
    private final Map<String, Long> qStartTimes = new ConcurrentHashMap<>();
    private final ScheduledExecutorService scheduler = Executors.newSingleThreadScheduledExecutor(r -> {
        Thread t = new Thread(r, "session-thread");
        t.setDaemon(true);
        return t;
    });
    private ScheduledFuture<?> questionTimer;
    private IStateReplicator replicator;

    public GameSession(String roomId, GameConfig config, List<Question> questions) {
        this.roomId = roomId; this.config = config;
        this.questions = Collections.unmodifiableList(questions);
    }

    public void setReplicator(IStateReplicator r) { this.replicator = r; }

    @FunctionalInterface
    interface RmiAction { void run() throws RemoteException; }

    private void safeNotify(PlayerSession ps, RmiAction action) {
        if (ps.isEjected()) return;
        try {
            action.run();
            ps.resetFailures();
        } catch (RemoteException e) {
            int f = ps.incrementFailures();
            log.warning("Callback échoué [" + ps.getUsername() + "] tentative " + f);
            if (f >= MAX_CALLBACK_FAILURES) {
                log.warning("Éjection de " + ps.getUsername() + " (trop d'échecs RMI)");
                ps.eject();
                players.remove(ps.getPlayerId());
                broadcastEvent(new GameEvent(GameEvent.Type.PLAYER_EJECTED,
                    ps.getUsername() + " a été éjecté (connexion perdue).", ps.getPlayerId(), null));
                try { UnicastRemoteObject.unexportObject(ps.getCallback(), true); }
                catch (Exception ignored) {}
            }
        }
    }

    public synchronized void addPlayer(String pid, String username, IPlayerCallback cb) {
        if (state.get() != State.WAITING)
            throw new IllegalStateException("Partie déjà commencée");
        if (players.size() >= config.getMaxPlayers())
            throw new IllegalStateException("Salle pleine (" + config.getMaxPlayers() + " max)");
        players.put(pid, new PlayerSession(pid, username, cb));
        broadcastEvent(new GameEvent(GameEvent.Type.PLAYER_JOINED,
            username + " a rejoint ! (" + players.size() + "/" + config.getMaxPlayers() + ")", pid, null));
        replicateJoin(pid, username);
    }

    public void removePlayer(String pid) {
        PlayerSession ps = players.remove(pid);
        if (ps != null) {
            broadcastEvent(new GameEvent(GameEvent.Type.PLAYER_LEFT,
                ps.getUsername() + " a quitté la partie.", pid, null));
        }
    }

    public boolean startGame() {
        if (!state.compareAndSet(State.WAITING, State.IN_PROGRESS)) return false;
        log.info("Session " + roomId + " démarrée avec " + players.size() + " joueur(s)");
        broadcastEvent(new GameEvent(GameEvent.Type.GAME_STARTED,
            "La partie commence ! " + questions.size() + " questions.", null, null));
        scheduleNextQuestion();
        return true;
    }

    private void scheduleNextQuestion() {
        int idx = qIndex.incrementAndGet();
        if (idx >= questions.size()) { endGame(); return; }

        Question q = questions.get(idx);
        long now = System.currentTimeMillis();
        players.keySet().forEach(pid -> qStartTimes.put(pid, now));

        players.values().parallelStream().forEach(ps ->
            safeNotify(ps, () -> ps.getCallback().onQuestionReceived(q, config.getSecondsPerQuestion()))
        );

        questionTimer = scheduler.schedule(() -> {
            broadcastEvent(new GameEvent(GameEvent.Type.TIME_UP,
                "Temps écoulé ! Bonne réponse : « " +
                q.getChoices().get(q.getCorrectIndex()) + " »", null, null));
            broadcastScores();
            scheduler.schedule(this::scheduleNextQuestion, 2, TimeUnit.SECONDS);
        }, config.getSecondsPerQuestion(), TimeUnit.SECONDS);
    }

    public synchronized void submitAnswer(String pid, int answerIdx) {
        if (state.get() != State.IN_PROGRESS) return;
        PlayerSession ps = players.get(pid);
        if (ps == null || ps.isEjected()) return;

        int idx = qIndex.get();
        if (idx < 0 || idx >= questions.size() || ps.hasAnswered(idx)) return;
        ps.markAnswered(idx);

        Question q = questions.get(idx);
        long start = qStartTimes.getOrDefault(pid, System.currentTimeMillis());
        long ms = System.currentTimeMillis() - start;
        boolean correct = q.isCorrect(answerIdx);

        if (correct) {
            long remaining = Math.max(0, (long) config.getSecondsPerQuestion() * 1000 - ms);
            int bonus = (int)(remaining / 1000) * 5;
            int total = q.getPoints() + bonus;
            ps.getScore().addScore(total);
            ps.getScore().recordAnswer(true, ms);
            safeNotify(ps, () -> ps.getCallback().onGameEvent(new GameEvent(
                GameEvent.Type.CORRECT_ANSWER,
                "✓ Bonne réponse ! +" + total + " pts (dont +" + bonus + " rapidité)",
                pid, total)));
            replicateScore(pid, ps.getScore().getScore());
        } else {
            ps.getScore().recordAnswer(false, ms);
            safeNotify(ps, () -> ps.getCallback().onGameEvent(new GameEvent(
                GameEvent.Type.WRONG_ANSWER, "✗ Mauvaise réponse.", pid, null)));
        }

        broadcastScores();

        if (allAnswered(idx)) {
            if (questionTimer != null) questionTimer.cancel(false);
            scheduler.schedule(this::scheduleNextQuestion, 1200, TimeUnit.MILLISECONDS);
        }
    }

    public void broadcastChat(String fromPid, String message) {
        PlayerSession sender = players.get(fromPid);
        if (sender == null) return;
        String name = sender.getUsername();
        players.values().parallelStream().forEach(ps ->
            safeNotify(ps, () -> ps.getCallback().onChatMessage(name, message))
        );
    }

    private void endGame() {
        state.set(State.FINISHED);
        ScoreBoard final_ = buildScoreBoard();
        players.values().parallelStream().forEach(ps ->
            safeNotify(ps, () -> ps.getCallback().onGameOver(final_))
        );
        log.info("Session " + roomId + " terminée.");
        scheduler.shutdown();
    }

    private boolean allAnswered(int idx) {
        return players.values().stream()
            .filter(ps -> !ps.isEjected())
            .allMatch(ps -> ps.hasAnswered(idx));
    }

    private ScoreBoard buildScoreBoard() {
        List<PlayerScore> scores = players.values().stream()
            .map(PlayerSession::getScore)
            .sorted()
            .toList();
        return new ScoreBoard(roomId, scores, qIndex.get() + 1, questions.size());
    }

    private void broadcastScores() {
        ScoreBoard sb = buildScoreBoard();
        players.values().parallelStream().forEach(ps ->
            safeNotify(ps, () -> ps.getCallback().onScoreUpdate(sb))
        );
    }

    private void broadcastEvent(GameEvent ev) {
        players.values().parallelStream().forEach(ps ->
            safeNotify(ps, () -> ps.getCallback().onGameEvent(ev))
        );
    }

    private void replicateJoin(String pid, String username) {
        if (replicator == null) return;
        try { replicator.replicatePlayerJoin(roomId, pid, username); }
        catch (RemoteException e) { log.warning("Réplication join échouée"); }
    }

    private void replicateScore(String pid, int score) {
        if (replicator == null) return;
        try { replicator.replicateScore(roomId, pid, score); }
        catch (RemoteException e) { log.warning("Réplication score échouée"); }
    }

    public State getState()         { return state.get(); }
    public String getRoomId()       { return roomId; }
    public int getPlayerCount()     { return players.size(); }
    public int getMaxPlayers()      { return config.getMaxPlayers(); }
    public GameConfig getConfig()   { return config; }
}