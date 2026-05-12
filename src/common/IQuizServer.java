package common;
import java.rmi.Remote;
import java.rmi.RemoteException;
import java.util.List;

public interface IQuizServer extends Remote {
    String registerPlayer(String username, String token, IPlayerCallback callback) throws RemoteException;
    void submitAnswer(String playerId, int answerIndex) throws RemoteException;
    void leaveGame(String playerId) throws RemoteException;
    ScoreBoard getLeaderboard() throws RemoteException;
    List<String> getAvailableRooms() throws RemoteException;
    String createRoom(String playerId, GameConfig config) throws RemoteException;
    void joinRoom(String roomId, String playerId) throws RemoteException;
    void startRoom(String roomId, String playerId) throws RemoteException;
    void sendChatMessage(String playerId, String message) throws RemoteException;
    ServerInfo getServerInfo() throws RemoteException;
}