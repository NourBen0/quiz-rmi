package server;

import common.IStateReplicator;
import java.rmi.RemoteException;
import java.rmi.server.UnicastRemoteObject;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.logging.Logger;

public class StateReplicatorImpl extends UnicastRemoteObject implements IStateReplicator {

    private static final Logger log = Logger.getLogger(StateReplicatorImpl.class.getName());

    // sessionId -> (playerId -> score)
    private final Map<String, Map<String, Integer>> scores = new ConcurrentHashMap<>();
    // sessionId -> (playerId -> username)
    private final Map<String, Map<String, String>> players = new ConcurrentHashMap<>();

    public StateReplicatorImpl() throws RemoteException { super(); }

    @Override
    public void replicatePlayerJoin(String sessionId, String pid, String username)
            throws RemoteException {
        players.computeIfAbsent(sessionId, k -> new ConcurrentHashMap<>()).put(pid, username);
        scores.computeIfAbsent(sessionId, k -> new ConcurrentHashMap<>()).put(pid, 0);
        log.fine("Répliqué : " + username + " → session " + sessionId);
    }

    @Override
    public void replicatePlayerLeave(String sessionId, String pid) throws RemoteException {
        Map<String, String> p = players.get(sessionId);
        if (p != null) p.remove(pid);
    }

    @Override
    public void replicateScore(String sessionId, String pid, int total)
            throws RemoteException {
        Map<String, Integer> s = scores.get(sessionId);
        if (s != null) s.put(pid, total);
    }

    @Override
    public void replicateSessionState(String sessionId, String stateJson)
            throws RemoteException {
        log.fine("État répliqué pour session " + sessionId + " : " + stateJson);
    }

    @Override
    public Map<String, Integer> getReplicatedScores(String sessionId)
            throws RemoteException {
        return scores.getOrDefault(sessionId, Map.of());
    }

    @Override
    public boolean isHealthy() throws RemoteException { return true; }
}