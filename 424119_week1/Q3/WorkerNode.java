import java.rmi.RemoteException;
import java.rmi.registry.LocateRegistry;
import java.rmi.registry.Registry;
import java.rmi.server.UnicastRemoteObject;

public class WorkerNode extends UnicastRemoteObject implements WorkerService {

    private final int port;

    public WorkerNode(int port) throws RemoteException {
        super();
        this.port = port;
    }

    @Override
    public int[] evaluateRange(String secret, String guess, int startIdx, int endIdx) throws RemoteException {
        int exact = 0;
        int misplaced = 0;

        for (int i = startIdx; i <= endIdx; i++) {
            char g = guess.charAt(i);
            if (g == secret.charAt(i)) {
                exact++; 
            } else if (secret.indexOf(g) != -1) {
                misplaced++; 
            }
        }

        System.out.println("[Worker on port " + port + "] Evaluated indices " + startIdx + "-" + endIdx
                + " for guess '" + guess + "' -> Exact: " + exact + ", Misplaced: " + misplaced);

        return new int[]{exact, misplaced};
    }

    public static void main(String[] args) {
        if (args.length < 1) {
            System.out.println("Usage: java WorkerNode <port>  (e.g., java WorkerNode 1101)");
            return;
        }
        try {
            int port = Integer.parseInt(args[0]);
            WorkerNode worker = new WorkerNode(port);
            Registry registry = LocateRegistry.createRegistry(port);
            registry.rebind("WorkerService", worker);
            System.out.println("Worker Node is running on port " + port + "...");
        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}