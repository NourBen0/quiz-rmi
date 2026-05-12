package common;
import java.rmi.Remote;
import java.rmi.RemoteException;

public interface IPlayerCallback extends Remote {
    void onQuestionReceived(Question question, int timeoutSeconds) throws RemoteException;
    void onScoreUpdate(ScoreBoard scoreBoard) throws RemoteException;
    void onGameEvent(GameEvent event) throws RemoteException;
    void onGameOver(ScoreBoard finalScores) throws RemoteException;
    void onChatMessage(String from, String message) throws RemoteException;
    void onPing() throws RemoteException;
}