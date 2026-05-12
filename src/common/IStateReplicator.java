package common;
import java.rmi.Remote;
import java.rmi.RemoteException;
import java.util.Map;

public interface IStateReplicator extends Remote {
    void replicatePlayerJoin(String sessionId, String playerId,
                              String username) throws RemoteException;
    void replicatePlayerLeave(String sessionId, String playerId) throws RemoteException;
    void replicateScore(String sessionId, String playerId,
                        int totalScore) throws RemoteException;
    void replicateSessionState(String sessionId,
                                String stateJson) throws RemoteException;
    Map<String, Integer> getReplicatedScores(String sessionId) throws RemoteException;
    boolean isHealthy() throws RemoteException;
}