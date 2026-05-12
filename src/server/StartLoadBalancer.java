package server;

import java.rmi.Naming;
import java.rmi.registry.LocateRegistry;

public class StartLoadBalancer {
    public static void main(String[] args) throws Exception {
        int port = args.length > 0 ? Integer.parseInt(args[0]) : 1098;
        LocateRegistry.createRegistry(port);
        LoadBalancerImpl lb = new LoadBalancerImpl();
        StateReplicatorImpl replicator = new StateReplicatorImpl();
        Naming.rebind("rmi://localhost:" + port + "/LoadBalancer", lb);
        Naming.rebind("rmi://localhost:" + port + "/StateReplicator", replicator);
        System.out.println("✅ LoadBalancer    → rmi://localhost:" + port + "/LoadBalancer");
        System.out.println("✅ StateReplicator → rmi://localhost:" + port + "/StateReplicator");
        Thread.currentThread().join();
    }
}