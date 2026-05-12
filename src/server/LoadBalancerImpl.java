package server;

import common.*;
import java.rmi.Naming;
import java.rmi.RemoteException;
import java.rmi.server.UnicastRemoteObject;
import java.security.MessageDigest;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.*;
import java.util.concurrent.*;
import java.util.logging.Logger;

public class LoadBalancerImpl extends UnicastRemoteObject implements ILoadBalancer {

    private static final Logger log = Logger.getLogger(LoadBalancerImpl.class.getName());
    private static final long HB_TIMEOUT_SEC = 15;
    private static final String SECRET = "QuizRMI-Secret-2025";

    private final Map<String, ServerInfo> servers = new ConcurrentHashMap<>();
    private final Map<String, Long> tokenExpiry   = new ConcurrentHashMap<>();
    private final ScheduledExecutorService health  =
        Executors.newSingleThreadScheduledExecutor();

    public LoadBalancerImpl() throws RemoteException {
        super();
        startHealthCheck();
        log.info("LoadBalancer démarré");
    }

    @Override
    public ServerInfo getBestServer() throws RemoteException {
        return servers.values().stream()
            .filter(ServerInfo::isAlive)
            .min(Comparator.comparingDouble(s ->
                s.getActiveConnections() * 0.7 + s.getCpuLoad() * 0.3))
            .orElseThrow(() -> new RemoteException("Aucun serveur disponible !"));
    }

    @Override
    public void registerServer(ServerInfo info) throws RemoteException {
        servers.put(info.getServerId(), info);
        log.info("Serveur enregistré : " + info.getServerId() + " @ " + info.getRmiUrl());
    }

    @Override
    public void unregisterServer(String id) throws RemoteException {
        servers.remove(id);
        log.info("Serveur retiré : " + id);
    }

    @Override
    public void heartbeat(String id, int conns, double cpu) throws RemoteException {
        ServerInfo s = servers.get(id);
        if (s != null) {
            s.setActiveConnections(conns);
            s.setCpuLoad(cpu);
            s.updateHeartbeat();
            s.setAlive(true);
        }
    }

    @Override
    public List<ServerInfo> getAllServers() throws RemoteException {
        return new ArrayList<>(servers.values());
    }

    @Override
    public String generateToken(String username) throws RemoteException {
        long exp = System.currentTimeMillis() + 3_600_000; // 1h
        String payload = username + ":" + exp;
        String token = payload + ":" + hmac(payload);
        tokenExpiry.put(token, exp);
        return token;
    }

    @Override
    public boolean validateToken(String token, String username) throws RemoteException {
        if (token == null || !token.contains(":")) return false;
        Long exp = tokenExpiry.get(token);
        if (exp == null || System.currentTimeMillis() > exp) {
            tokenExpiry.remove(token);
            return false;
        }
        String[] parts = token.split(":");
        if (parts.length < 3) return false;
        String payload = parts[0] + ":" + parts[1];
        String expected = hmac(payload);
        return parts[2].equals(expected) && parts[0].equals(username);
    }

    private String hmac(String data) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            md.update((data + SECRET).getBytes());
            byte[] hash = md.digest();
            StringBuilder sb = new StringBuilder();
            for (byte b : hash) sb.append(String.format("%02x", b));
            return sb.substring(0, 16);
        } catch (Exception e) {
            return String.valueOf(data.hashCode());
        }
    }

    private void startHealthCheck() {
        health.scheduleAtFixedRate(() -> {
            Instant threshold = Instant.now().minus(HB_TIMEOUT_SEC, ChronoUnit.SECONDS);
            servers.values().forEach(s -> {
                if (s.getLastHeartbeat().isBefore(threshold) && s.isAlive()) {
                    s.setAlive(false);
                    log.warning("ALERTE : Serveur " + s.getServerId() + " hors ligne !");
                    scheduleReconnect(s);
                }
            });
            long now = System.currentTimeMillis();
            tokenExpiry.entrySet().removeIf(e -> now > e.getValue());
        }, 5, 5, TimeUnit.SECONDS);
    }

    private void scheduleReconnect(ServerInfo s) {
        health.schedule(() -> {
            try {
                IQuizServer remote = (IQuizServer) Naming.lookup(s.getRmiUrl());
                remote.getServerInfo();
                s.setAlive(true);
                log.info("Serveur " + s.getServerId() + " de nouveau en ligne !");
            } catch (Exception e) {
                log.warning("Reconnexion échouée pour " + s.getServerId());
            }
        }, 5, TimeUnit.SECONDS);
    }
}