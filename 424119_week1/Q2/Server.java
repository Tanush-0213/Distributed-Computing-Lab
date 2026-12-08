import java.rmi.RemoteException;
import java.rmi.registry.LocateRegistry;
import java.rmi.registry.Registry;
import java.rmi.server.UnicastRemoteObject;

public class Server extends UnicastRemoteObject implements Service {

    enum GameState {
        WAITING_FOR_PLAYERS,
        PLAYER_TURN,
        GAME_OVER
    }

    private final int MAX_PLAYERS = 2;        
    private final long TURN_LIMIT_MS = 20000; 

    private int[] piles = {3, 4, 5};         
    private GameState currentState;
    private int registeredPlayers = 0;
    private int currentPlayerTurn = 1;        
    private long turnStartTime;               
    private String winnerMessage = "";

    public Server() throws RemoteException {
        super();
        currentState = GameState.WAITING_FOR_PLAYERS;
        startTimeoutMonitor(); 
    }

    private void startTimeoutMonitor() {
        Thread monitor = new Thread(() -> {
            while (true) {
                try {
                    Thread.sleep(1000); 
                    checkTimeout();
                } catch (InterruptedException e) {
                    break;
                }
            }
        });
        monitor.setDaemon(true); 
        monitor.start();
    }

    private synchronized void checkTimeout() {
        if (currentState == GameState.PLAYER_TURN) {
            long elapsed = System.currentTimeMillis() - turnStartTime;
            if (elapsed >= TURN_LIMIT_MS) {
                System.out.println("TIMEOUT! Player " + currentPlayerTurn + " failed to respond in 20s. Skipping turn...");
                nextTurn();
            }
        }
    }

    private void nextTurn() {
        currentPlayerTurn = (currentPlayerTurn % MAX_PLAYERS) + 1;
        turnStartTime = System.currentTimeMillis();
        System.out.println("Now it is Player " + currentPlayerTurn + "'s turn.");
    }

    @Override
    public synchronized int registerPlayer() throws RemoteException {
        if (registeredPlayers < MAX_PLAYERS) {
            registeredPlayers++;
            System.out.println("Player " + registeredPlayers + " registered.");
            if (registeredPlayers == MAX_PLAYERS) {
                currentState = GameState.PLAYER_TURN;
                turnStartTime = System.currentTimeMillis(); 
                System.out.println("All players joined! Game Started. Player 1's turn.");
            }
            return registeredPlayers;
        }
        return -1; // Game is full
    }

    @Override
    public synchronized String makeMove(int playerId, int pileIndex, int count) throws RemoteException {
        checkTimeout(); // Always check timeout before processing a move

        if (currentState == GameState.WAITING_FOR_PLAYERS) {
            return "REJECTED: Waiting for all players to join.";
        }
        if (currentState == GameState.GAME_OVER) {
            return "REJECTED: Game is already over. " + winnerMessage;
        }

        if (playerId != currentPlayerTurn) {
            return "REJECTED: Not your turn! Currently Player " + currentPlayerTurn + "'s turn.";
        }

        if (pileIndex < 0 || pileIndex >= piles.length) {
            return "REJECTED: Invalid pile number. Choose between 0 and " + (piles.length - 1);
        }
        if (count < 1 || count > piles[pileIndex]) {
            return "REJECTED: Invalid count! Pile " + pileIndex + " only has " + piles[pileIndex] + " objects.";
        }

        piles[pileIndex] -= count;
        System.out.println("Player " + playerId + " removed " + count + " from Pile " + pileIndex);

        if (allPilesEmpty()) {
            currentState = GameState.GAME_OVER;
            winnerMessage = "Player " + playerId + " removed the last object and WINS!";
            System.out.println(winnerMessage);
            return "MOVE ACCEPTED. " + winnerMessage;
        } else {
            nextTurn();
            return "MOVE ACCEPTED. Next turn: Player " + currentPlayerTurn;
        }
    }

    private boolean allPilesEmpty() {
        for (int p : piles) {
            if (p > 0) return false;
        }
        return true;
    }

    @Override
    public synchronized String getPiles() throws RemoteException {
        StringBuilder sb = new StringBuilder("\n--- CURRENT PILES ---\n");
        for (int i = 0; i < piles.length; i++) {
            sb.append("Pile ").append(i).append(": ").append(piles[i]).append(" objects\n");
        }
        return sb.toString();
    }

    @Override
    public synchronized String getStatus() throws RemoteException {
        checkTimeout();
        if (currentState == GameState.WAITING_FOR_PLAYERS) {
            return "State: WAITING_FOR_PLAYERS (" + registeredPlayers + "/" + MAX_PLAYERS + ")";
        }
        if (currentState == GameState.GAME_OVER) {
            return winnerMessage;
        }
        long secondsLeft = Math.max(0, (TURN_LIMIT_MS - (System.currentTimeMillis() - turnStartTime)) / 1000);
        return "State: PLAYER_TURN | Turn: Player " + currentPlayerTurn + " | Time left: " + secondsLeft + "s";
    }

    @Override
    public synchronized boolean isGameOver() throws RemoteException {
        return currentState == GameState.GAME_OVER;
    }

    public static void main(String[] args) {
        try {
            Server server = new Server();
            Registry registry = LocateRegistry.createRegistry(1099);
            registry.rebind("NimService", server);
            System.out.println("Distributed Nim RMI Server is running on port 1099...");
        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}