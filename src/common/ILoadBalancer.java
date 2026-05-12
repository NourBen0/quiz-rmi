package common;
import java.rmi.Remote;
import java.rmi.RemoteException;
import java.util.List;

public interface ILoadBalancer extends Remote {
    ServerInfo getBestServer() throws RemoteException;
    void registerServer(ServerInfo info) throws RemoteException;
    void unregisterServer(String serverId) throws RemoteException;
    void heartbeat(String serverId, int activeConnections, double cpuLoad) throws RemoteException;
    List<ServerInfo> getAllServers() throws RemoteException;
    String generateToken(String username) throws RemoteException;
    boolean validateToken(String token, String username) throws RemoteException;
}