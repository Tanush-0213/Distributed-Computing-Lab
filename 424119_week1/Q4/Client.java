import java.rmi.registry.LocateRegistry;
import java.rmi.registry.Registry;
import java.util.Scanner;

public class Client {
    public static void main(String[] args) {
        try {
            String serverIP = (args.length > 0) ? args[0] : "localhost";

            Registry registry = LocateRegistry.getRegistry(serverIP, 1099);
            Service game = (Service) registry.lookup("TreasureHuntService");

            int myId = game.registerExplorer();
            if (myId == -1) {
                System.out.println("Cannot join: Mission is full or already complete.");
                return;
            }
            System.out.println("Connected! You are Explorer " + myId);

            Scanner sc = new Scanner(System.in);

            while (!game.isMissionComplete()) {
                System.out.println(game.getGrid());
                System.out.println(game.getSharedLog());
                System.out.print("Move [W/A/S/D], [R] Refresh, or [Q] Quit: ");
                String input = sc.nextLine().trim().toUpperCase();

                if (input.equals("Q")) {
                    System.out.println(game.disconnect(myId));
                    break;
                }
                if (input.equals("R")) continue;

                String response = game.move(myId, input);
                System.out.println("Server says -> " + response);
            }

            if (game.isMissionComplete()) {
                System.out.println(game.getGrid());
                System.out.println(game.getSharedLog());
                System.out.println("MISSION ACCOMPLISHED!");
            }
            sc.close();

        } catch (Exception e) {
            System.out.println("Client error: " + e.getMessage());
            e.printStackTrace();
        }
    }
}