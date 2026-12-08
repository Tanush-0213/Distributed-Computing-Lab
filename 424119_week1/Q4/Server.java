import java.rmi.RemoteException;
import java.rmi.registry.LocateRegistry;
import java.rmi.registry.Registry;
import java.rmi.server.UnicastRemoteObject;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class Server extends UnicastRemoteObject implements Service {

    enum MissionState {
        EXPLORING,
        MISSION_COMPLETE
    }

    static class Explorer {
        int id;
        int row, col;
        int energy;
        int treasuresFound;
        boolean active;

        Explorer(int id, int row, int col) {
            this.id = id;
            this.row = row;
            this.col = col;
            this.energy = 10; 
            this.treasuresFound = 0;
            this.active = true;
        }
    }

    private final int SIZE = 5;
    private char[][] grid;
    private int treasuresRemaining = 3;
    private MissionState currentState = MissionState.EXPLORING;

    private final Map<Integer, Explorer> explorers = new HashMap<>();
    private final List<String> sharedLog = new ArrayList<>();
    private int nextExplorerId = 1;

    public Server() throws RemoteException {
        super();
        grid = new char[][]{
            {'.', '.', '#', '.', 'T'},
            {'.', 'X', '.', '.', '.'},
            {'.', '.', 'T', '#', '.'},
            {'#', '.', '.', 'X', '.'},
            {'T', '.', '.', '.', '.'}
        };
        sharedLog.add("Mission Started! Find all 3 Treasures (T). Avoid Traps (X) and Walls (#).");
    }

    @Override
    public synchronized int registerExplorer() throws RemoteException {
        if (currentState == MissionState.MISSION_COMPLETE) return -1;

        int[][] spawnPoints = {{0, 0}, {4, 4}, {0, 3}, {4, 1}};
        if (nextExplorerId > spawnPoints.length) return -1;

        int r = spawnPoints[nextExplorerId - 1][0];
        int c = spawnPoints[nextExplorerId - 1][1];

        Explorer exp = new Explorer(nextExplorerId, r, c);
        explorers.put(nextExplorerId, exp);
        sharedLog.add("Explorer " + nextExplorerId + " joined at (" + r + "," + c + ").");
        System.out.println("Explorer " + nextExplorerId + " registered at (" + r + "," + c + ")");

        return nextExplorerId++;
    }

    @Override
    public synchronized String move(int explorerId, String direction) throws RemoteException {
        if (currentState == MissionState.MISSION_COMPLETE) {
            return "MISSION COMPLETE! No further moves allowed.";
        }

        Explorer exp = explorers.get(explorerId);
        if (exp == null || !exp.active) {
            return "REJECTED: Explorer is not active or has disconnected.";
        }
        if (exp.energy <= 0) {
            return "REJECTED: Out of energy! You can no longer move.";
        }

        int newR = exp.row;
        int newC = exp.col;
        switch (direction.toUpperCase()) {
            case "W": newR--; break;
            case "S": newR++; break;
            case "A": newC--; break;
            case "D": newC++; break;
            default: return "REJECTED: Invalid direction! Use W (Up), S (Down), A (Left), D (Right).";
        }

        if (newR < 0 || newR >= SIZE || newC < 0 || newC >= SIZE) {
            return "REJECTED: Out of bounds! Cannot leave the 5x5 grid.";
        }

        if (grid[newR][newC] == '#') {
            return "REJECTED: Obstacle (#) at (" + newR + "," + newC + ")!";
        }

        for (Explorer other : explorers.values()) {
            if (other.active && other.id != explorerId && other.row == newR && other.col == newC) {
                return "REJECTED: Collision! Cell (" + newR + "," + newC + ") is occupied by Explorer " + other.id;
            }
        }

        exp.row = newR;
        exp.col = newC;
        exp.energy -= 1;

        String eventMsg = "Moved to (" + newR + "," + newC + ").";

        if (grid[newR][newC] == 'T') {
            grid[newR][newC] = '.'; 
            treasuresRemaining--;
            exp.treasuresFound++;
            exp.energy += 2; 
            eventMsg += " FOUND A TREASURE! (+2 Energy). Treasures left: " + treasuresRemaining;
            sharedLog.add("[DISCOVERY] Explorer " + explorerId + " found a TREASURE at (" + newR + "," + newC + ")!");
        } else if (grid[newR][newC] == 'X') {
            exp.energy = Math.max(0, exp.energy - 3); 
            eventMsg += " STEPPED ON A TRAP! (-3 Energy).";
            sharedLog.add("[WARNING] Explorer " + explorerId + " triggered a TRAP at (" + newR + "," + newC + ")!");
        }

        System.out.println("Explorer " + explorerId + ": " + eventMsg + " [Energy: " + exp.energy + "]");

        // Check Mission Completion
        if (treasuresRemaining == 0) {
            currentState = MissionState.MISSION_COMPLETE;
            sharedLog.add("MISSION COMPLETE! All treasures have been discovered!");
            return eventMsg + " | ALL TREASURES FOUND! MISSION COMPLETE!";
        }

        return eventMsg + " | Remaining Energy: " + exp.energy;
    }

    @Override
    public synchronized String disconnect(int explorerId) throws RemoteException {
        Explorer exp = explorers.get(explorerId);
        if (exp != null && exp.active) {
            exp.active = false; // Frees their cell immediately!
            sharedLog.add("[DISCONNECT] Explorer " + explorerId + " left the mission. Cell (" + exp.row + "," + exp.col + ") is now free.");
            System.out.println("Explorer " + explorerId + " disconnected.");
            return "Disconnected safely. Your cell has been freed.";
        }
        return "Already disconnected.";
    }

    @Override
    public synchronized String getGrid() throws RemoteException {
        char[][] display = new char[SIZE][SIZE];
        for (int i = 0; i < SIZE; i++) {
            System.arraycopy(grid[i], 0, display[i], 0, SIZE);
        }
        for (Explorer exp : explorers.values()) {
            if (exp.active) {
                display[exp.row][exp.col] = (char) ('0' + exp.id);
            }
        }

        StringBuilder sb = new StringBuilder("\n--- TREASURE MAP (Treasures Left: " + treasuresRemaining + ") ---\n");
        for (int i = 0; i < SIZE; i++) {
            for (int j = 0; j < SIZE; j++) {
                sb.append(display[i][j]).append(" ");
            }
            sb.append("\n");
        }
        return sb.toString();
    }

    @Override
    public synchronized String getSharedLog() throws RemoteException {
        StringBuilder sb = new StringBuilder("--- SHARED DISCOVERY LOG ---\n");
        int start = Math.max(0, sharedLog.size() - 5);
        for (int i = start; i < sharedLog.size(); i++) {
            sb.append(" * ").append(sharedLog.get(i)).append("\n");
        }
        return sb.toString();
    }

    @Override
    public synchronized boolean isMissionComplete() throws RemoteException {
        return currentState == MissionState.MISSION_COMPLETE;
    }

    public static void main(String[] args) {
        try {
            Server server = new Server();
            Registry registry = LocateRegistry.createRegistry(1099);
            registry.rebind("TreasureHuntService", server);
            System.out.println("Distributed Treasure Hunt RMI Server is running on port 1099...");
        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}