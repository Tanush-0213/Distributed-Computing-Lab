import java.rmi.RemoteException;
import java.rmi.registry.LocateRegistry;
import java.rmi.registry.Registry;
import java.rmi.server.UnicastRemoteObject;

public class Server extends UnicastRemoteObject implements Service{
    enum GameState {
        WAITING_FOR_PLAYERS,
        PLAYER_X_TURN,
        PLAYER_O_TURN,
        GAME_OVER
    }

    private char[][] board;
    private GameState currentState;
    private int playerCount;
    private String winnerMessage;

    public Server() throws RemoteException {
        super(); // Exports this object so remote clients can call it
        board = new char[3][3];
        for (int i = 0; i < 3; i++) {
            for (int j = 0; j < 3; j++) {
                board[i][j] = '-';
            }
        }
        currentState = GameState.WAITING_FOR_PLAYERS;
        playerCount = 0;
        winnerMessage = "";
    }

    @Override
    public synchronized char registerPlayer() throws RemoteException {
        if (playerCount == 0) {
            playerCount++;
            System.out.println("Player X registered. Waiting for Player O...");
            return 'X';
        } else if (playerCount == 1) {
            playerCount++;
            currentState = GameState.PLAYER_X_TURN; // State Transition!
            System.out.println("Player O registered. Game Started! State: PLAYER_X_TURN");
            return 'O';
        } else {
            return 'F'; // Game is full
        }
    }

    @Override
    public synchronized String makeMove(char player, int row, int col) throws RemoteException {
        if (currentState == GameState.WAITING_FOR_PLAYERS) {
            return "REJECTED: Waiting for second player to join.";
        }
        if (currentState == GameState.GAME_OVER) {
            return "REJECTED: Game is already over. " + winnerMessage;
        }

        if ((currentState == GameState.PLAYER_X_TURN && player != 'X') ||
            (currentState == GameState.PLAYER_O_TURN && player != 'O')) {
            return "REJECTED: Invalid operation! It is not your turn.";
        }

        if (row < 0 || row > 2 || col < 0 || col > 2) {
            return "REJECTED: Coordinates must be between 0 and 2.";
        }
        if (board[row][col] != '-') {
            return "REJECTED: Cell (" + row + "," + col + ") is already occupied!";
        }

        board[row][col] = player;
        System.out.println("Player " + player + " moved to (" + row + "," + col + ")");

        if (checkWin(player)) {
            currentState = GameState.GAME_OVER;
            winnerMessage = "Player " + player + " WINS!";
            return "MOVE ACCEPTED. " + winnerMessage;
        } else if (isBoardFull()) {
            currentState = GameState.GAME_OVER;
            winnerMessage = "It's a DRAW!";
            return "MOVE ACCEPTED. " + winnerMessage;
        } else {
            // Switch turns
            currentState = (player == 'X') ? GameState.PLAYER_O_TURN : GameState.PLAYER_X_TURN;
            return "MOVE ACCEPTED. Next turn: " + currentState;
        }
    }

    private boolean checkWin(char p) {
        for (int i = 0; i < 3; i++) {
            if (board[i][0] == p && board[i][1] == p && board[i][2] == p) return true; // Row
            if (board[0][i] == p && board[1][i] == p && board[2][i] == p) return true; // Col
        }
        if (board[0][0] == p && board[1][1] == p && board[2][2] == p) return true; // Main Diagonal
        else if (board[0][2] == p && board[1][1] == p && board[2][0] == p) return true; // Anti-Diagonal
        return false;
    }

    private boolean isBoardFull() {
        for (int i = 0; i < 3; i++)
            for (int j = 0; j < 3; j++)
                if (board[i][j] == '-') return false;
        return true;
    }

    @Override
    public synchronized String getBoard() throws RemoteException {
        StringBuilder sb = new StringBuilder("\n  0 1 2\n");
        for (int i = 0; i < 3; i++) {
            sb.append(i).append(" ");
            for (int j = 0; j < 3; j++) {
                sb.append(board[i][j]).append(" ");
            }
            sb.append("\n");
        }
        return sb.toString();
    }

    @Override
    public synchronized String getStatus() throws RemoteException {
        if (currentState == GameState.GAME_OVER) return winnerMessage;
        return "Current State: " + currentState;
    }

    @Override
    public synchronized boolean isGameOver() throws RemoteException {
        return currentState == GameState.GAME_OVER;
    }

    public static void main(String[] args) {
        try {
            Server server = new Server();
            // Create RMI Registry automatically on Port 1099
            Registry registry = LocateRegistry.createRegistry(1099);
            // Bind our server object to a name in the registry
            registry.rebind("TicTacToeService", server);
            System.out.println("Tic-Tac-Toe RMI Server is running on port 1099...");
        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}