package common;
import java.io.Serializable;
import java.time.Instant;

public class ServerInfo implements Serializable {
    private static final long serialVersionUID = 1L;
    private final String serverId;
    private final String host;
    private final int port;
    private int activeConnections;
    private double cpuLoad;
    private Instant lastHeartbeat;
    private boolean alive;

    public ServerInfo(String serverId, String host, int port) {
        this.serverId = serverId; this.host = host; this.port = port;
        this.alive = true; this.lastHeartbeat = Instant.now();
    }

    public String getServerId()    { return serverId; }
    public String getHost()        { return host; }
    public int getPort()           { return port; }
    public int getActiveConnections() { return activeConnections; }
    public double getCpuLoad()     { return cpuLoad; }
    public boolean isAlive()       { return alive; }
    public Instant getLastHeartbeat() { return lastHeartbeat; }
    public void setAlive(boolean v){ alive = v; }
    public void setActiveConnections(int n) { activeConnections = n; }
    public void setCpuLoad(double v){ cpuLoad = v; }
    public void updateHeartbeat()  { lastHeartbeat = Instant.now(); }
    public String getRmiUrl() {
        return "rmi://" + host + ":" + port + "/QuizServer-" + serverId;
    }
}