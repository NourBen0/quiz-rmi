
package server;

import common.IMonitor;
import java.lang.management.*;
import java.rmi.RemoteException;
import java.rmi.server.UnicastRemoteObject;
import java.util.*;
import java.util.concurrent.CopyOnWriteArrayList;

public class MonitorImpl extends UnicastRemoteObject implements IMonitor {

    private final String serverId;
    private final List<String> alerts = new CopyOnWriteArrayList<>();
    private final long startTime = System.currentTimeMillis();
    private int peakConnections = 0;

    public MonitorImpl(String serverId) throws RemoteException {
        super();
        this.serverId = serverId;
    }

    public void recordConnections(int n) {
        if (n > peakConnections) peakConnections = n;
        if (n > 50) addAlert("Connexions élevées : " + n);
    }

    public void addAlert(String msg) {
        alerts.add("[" + new Date() + "] " + msg);
        if (alerts.size() > 100) alerts.remove(0);
    }

    @Override
    public Map<String, Object> getStats() throws RemoteException {
        Runtime rt = Runtime.getRuntime();
        OperatingSystemMXBean os = ManagementFactory.getOperatingSystemMXBean();
        Map<String, Object> stats = new LinkedHashMap<>();
        stats.put("serverId", serverId);
        stats.put("uptimeMs", System.currentTimeMillis() - startTime);
        stats.put("freeMemoryMB", rt.freeMemory() / 1_048_576);
        stats.put("totalMemoryMB", rt.totalMemory() / 1_048_576);
        stats.put("maxMemoryMB", rt.maxMemory() / 1_048_576);
        stats.put("memoryUsagePct",
            (double)(rt.totalMemory() - rt.freeMemory()) / rt.maxMemory() * 100);
        stats.put("availableProcessors", rt.availableProcessors());
        stats.put("systemLoadAvg", os.getSystemLoadAverage());
        stats.put("peakConnections", peakConnections);
        stats.put("activeAlerts", alerts.size());
        return stats;
    }

    @Override
    public List<String> getAlerts() throws RemoteException {
        return new ArrayList<>(alerts);
    }

    @Override
    public void clearAlerts() throws RemoteException {
        alerts.clear();
    }
}