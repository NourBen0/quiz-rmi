package common;
import java.rmi.Remote;
import java.rmi.RemoteException;
import java.util.List;

public interface IScoreBoard extends Remote {
    void updateScore(String playerId, String username, int points,
                     boolean correct, long responseMs) throws RemoteException;
    List<PlayerScore> getTopScores(int limit) throws RemoteException;
    List<PlayerScore> getSessionScores(String sessionId) throws RemoteException;
    void resetSession(String sessionId) throws RemoteException;
    void persistScores() throws RemoteException;
}