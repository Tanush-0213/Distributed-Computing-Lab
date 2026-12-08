import java.rmi.RemoteException;
import java.rmi.registry.LocateRegistry;
import java.rmi.registry.Registry;
import java.rmi.server.UnicastRemoteObject;

public class Server extends UnicastRemoteObject implements Service {

    // 1. State Machine States
    enum GameState {
        WAITING_FOR_GUESS,
        DISTRIBUTING_TO_WORKERS,
        AGGREGATING_RESULTS,
        GAME_OVER
    }

    private final String SECRET_CODE = "4271"; // 4 unique digits
    private final int MAX_ATTEMPTS = 10;

    private final String worker1IP;
    private final String worker2IP;

    private GameState currentState;
    private int attempts = 0;
    private String finalMessage = "";

    public Server(String w1IP, String w2IP) throws RemoteException {
        super();
        this.worker1IP = w1IP;
        this.worker2IP = w2IP;
        this.currentState = GameState.WAITING_FOR_GUESS;
    }

    @Override
    public synchronized String submitGuess(String playerName, String guess) throws RemoteException {
        if (currentState == GameState.GAME_OVER) {
            return "REJECTED: Game is already over! " + finalMessage;
        }

        if (guess == null || !guess.matches("\\d{4}")) {
            return "REJECTED: Invalid input! Please enter exactly 4 digits (e.g., 1234).";
        }

        currentState = GameState.DISTRIBUTING_TO_WORKERS;
        System.out.println("\n[" + currentState + "] Player " + playerName + " guessed: " + guess);

        int[] part1 = null;
        int[] part2 = null;

        try {
            Registry reg1 = LocateRegistry.getRegistry(worker1IP, 1101);
            WorkerService w1 = (WorkerService) reg1.lookup("WorkerService");
            part1 = w1.evaluateRange(SECRET_CODE, guess, 0, 1);
        } catch (Exception e) {
            System.out.println("ERROR: Worker 1 (port 1101) failed or is unreachable!");
        }

        try {
            Registry reg2 = LocateRegistry.getRegistry(worker2IP, 1102);
            WorkerService w2 = (WorkerService) reg2.lookup("WorkerService");
            part2 = w2.evaluateRange(SECRET_CODE, guess, 2, 3);
        } catch (Exception e) {
            System.out.println("ERROR: Worker 2 (port 1102) failed or is unreachable!");
        }

        currentState = GameState.AGGREGATING_RESULTS;

        if (part1 == null || part2 == null) {
            currentState = GameState.WAITING_FOR_GUESS; // Roll back safely
            String missing = (part1 == null ? "Worker 1 " : "") + (part2 == null ? "Worker 2" : "");
            return "INCOMPLETE RESPONSE: Could not contact " + missing.trim() + ". Attempt not counted. Please retry.";
        }

        int totalExact = part1[0] + part2[0];
        int totalMisplaced = part1[1] + part2[1];
        attempts++;

        System.out.println("[" + currentState + "] Combined -> Exact: " + totalExact + ", Misplaced: " + totalMisplaced);

        if (totalExact == 4) {
            currentState = GameState.GAME_OVER;
            finalMessage = "CODE BROKEN by " + playerName + " in " + attempts + " attempts! Secret was: " + SECRET_CODE;
            return "SUCCESS! " + finalMessage;
        } else if (attempts >= MAX_ATTEMPTS) {
            currentState = GameState.GAME_OVER;
            finalMessage = "Max attempts (" + MAX_ATTEMPTS + ") reached! Game Over. Secret was: " + SECRET_CODE;
            return "Exact: " + totalExact + ", Misplaced: " + totalMisplaced + " | " + finalMessage;
        } else {
            currentState = GameState.WAITING_FOR_GUESS;
            return "Feedback -> Exact: " + totalExact + ", Misplaced: " + totalMisplaced
                    + " | Attempts left: " + (MAX_ATTEMPTS - attempts);
        }
    }

    @Override
    public synchronized String getStatus() throws RemoteException {
        if (currentState == GameState.GAME_OVER) return finalMessage;
        return "State: " + currentState + " | Attempts used: " + attempts + "/" + MAX_ATTEMPTS;
    }

    @Override
    public synchronized boolean isGameOver() throws RemoteException {
        return currentState == GameState.GAME_OVER;
    }

    public static void main(String[] args) {
        try {
            // Optional args: java Server <worker1IP> <worker2IP>
            String w1IP = (args.length > 0) ? args[0] : "localhost";
            String w2IP = (args.length > 1) ? args[1] : "localhost";

            Server server = new Server(w1IP, w2IP);
            Registry registry = LocateRegistry.createRegistry(1099);
            registry.rebind("MastermindService", server);
            System.out.println("Mastermind Aggregator Server running on port 1099...");
            System.out.println("Expecting Worker 1 at " + w1IP + ":1101 and Worker 2 at " + w2IP + ":1102");
        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}