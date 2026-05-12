package common;
import java.rmi.Remote;
import java.rmi.RemoteException;
import java.util.List;
import java.util.Map;

public interface IMonitor extends Remote {
    Map<String, Object> getStats() throws RemoteException;
    List<String> getAlerts() throws RemoteException;
    void clearAlerts() throws RemoteException;
}