import java.rmi.registry.LocateRegistry;
import java.rmi.registry.Registry;
import java.util.Scanner;

public class Client {
    public static void main(String[] args) {
        try {
            String serverIP = (args.length > 0) ? args[0] : "localhost";

            Registry registry = LocateRegistry.getRegistry(serverIP, 1099);
            Service game = (Service) registry.lookup("NimService");

            int myId = game.registerPlayer();
            if (myId == -1) {
                System.out.println("Game is full! Exiting.");
                return;
            }
            System.out.println("Connected! You are Player " + myId);

            Scanner sc = new Scanner(System.in);

            while (!game.isGameOver()) {
                System.out.println(game.getPiles());
                System.out.println(game.getStatus());
                System.out.print("Enter [pileIndex] [count] (or -1 -1 to refresh): ");
                int pile = sc.nextInt();
                int count = sc.nextInt();

                if (pile == -1) continue; 

                String response = game.makeMove(myId, pile, count);
                System.out.println("Server says -> " + response);
            }

            System.out.println(game.getPiles());
            System.out.println("FINAL RESULT: " + game.getStatus());
            sc.close();

        } catch (Exception e) {
            System.out.println("Client error: " + e.getMessage());
            e.printStackTrace();
        }
    }
}