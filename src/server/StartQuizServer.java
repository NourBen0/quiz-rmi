package server;

import common.*;
import java.rmi.Naming;
import java.rmi.registry.LocateRegistry;
import java.util.UUID;
import java.util.concurrent.*;

public class StartQuizServer {

    public static void main(String[] args) throws Exception {
        String serverId = args.length > 0 ? args[0]
            : "S" + UUID.randomUUID().toString().substring(0, 4).toUpperCase();
        int port = args.length > 1 ? Integer.parseInt(args[1]) : 1099;
        String lbHost = args.length > 2 ? args[2] : "localhost";

        LocateRegistry.createRegistry(port);

        QuizServerImpl server = new QuizServerImpl(serverId);
        MonitorImpl monitor  = new MonitorImpl(serverId);
        String serverUrl = "rmi://localhost:" + port + "/QuizServer-" + serverId;
        String monitorUrl = "rmi://localhost:" + port + "/Monitor-" + serverId;

        Naming.rebind(serverUrl, server);
        Naming.rebind(monitorUrl, monitor);

        System.out.println("✅ QuizServer  → " + serverUrl);
        System.out.println("✅ Monitor     → " + monitorUrl);

        try {
            ILoadBalancer lb = (ILoadBalancer) Naming.lookup(
                "rmi://" + lbHost + ":1098/LoadBalancer");
            IStateReplicator rep = (IStateReplicator) Naming.lookup(
                "rmi://" + lbHost + ":1098/StateReplicator");

            server.setReplicator(rep);
            server.setLoadBalancer(lb);

            ServerInfo info = new ServerInfo(serverId, "localhost", port);
            lb.registerServer(info);
            System.out.println("✅ Enregistré auprès du LoadBalancer");

            ScheduledExecutorService hb = Executors.newSingleThreadScheduledExecutor();
            hb.scheduleAtFixedRate(() -> {
                try {
                    ServerInfo si = server.getServerInfo();
                    lb.heartbeat(serverId, si.getActiveConnections(), si.getCpuLoad());
                    monitor.recordConnections(si.getActiveConnections());
                } catch (Exception e) {
                    System.err.println("⚠ Heartbeat échoué : " + e.getMessage());
                }
            }, 5, 5, TimeUnit.SECONDS);

        } catch (Exception e) {
            System.err.println("⚠ LoadBalancer inaccessible, mode standalone : " + e.getMessage());
        }

        Thread.currentThread().join();
    }
}