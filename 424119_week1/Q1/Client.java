import java.rmi.registry.LocateRegistry;
import java.rmi.registry.Registry;
import java.util.Scanner;

public class Client {
    public static void main(String[] args) {
        try {
            String serverIP = (args.length > 0) ? args[0] : "localhost";

            Registry registry = LocateRegistry.getRegistry(serverIP, 1099);
            Service game = (Service) registry.lookup("TicTacToeService");

            char mySymbol = game.registerPlayer();
            if (mySymbol == 'F') {
                System.out.println("Game is already full! Exiting.");
                return;
            }
            System.out.println("Connected! You are Player " + mySymbol);

            Scanner sc = new Scanner(System.in);

            while (!game.isGameOver()) {
                System.out.println(game.getBoard());
                System.out.println(game.getStatus());
                System.out.print("Enter row (0-2) and col (0-2) [or -1 -1 to refresh]: ");
                int row = sc.nextInt();
                int col = sc.nextInt();

                if (row == -1) continue; // Just refreshes the board/status

                String response = game.makeMove(mySymbol, row, col);
                System.out.println("Server says -> " + response);
            }

            System.out.println(game.getBoard());
            System.out.println("FINAL RESULT: " + game.getStatus());
            sc.close();

        } catch (Exception e) {
            System.out.println("Client error: " + e.getMessage());
            e.printStackTrace();
        }
    }
}