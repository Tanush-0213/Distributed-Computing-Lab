import java.rmi.registry.LocateRegistry;
import java.rmi.registry.Registry;
import java.util.Scanner;

public class Client {
    public static void main(String[] args) {
        try {
            String serverIP = (args.length > 0) ? args[0] : "localhost";

            Registry registry = LocateRegistry.getRegistry(serverIP, 1099);
            Service game = (Service) registry.lookup("MastermindService");

            Scanner sc = new Scanner(System.in);
            System.out.print("Enter your player name: ");
            String name = sc.nextLine();

            System.out.println("Connected to Distributed Mastermind! Crack the 4-digit secret code.");

            while (!game.isGameOver()) {
                System.out.println("\n" + game.getStatus());
                System.out.print("Enter 4-digit guess: ");
                String guess = sc.nextLine().trim();

                String response = game.submitGuess(name, guess);
                System.out.println("Server says -> " + response);
            }

            System.out.println("\nFINAL RESULT: " + game.getStatus());
            sc.close();

        } catch (Exception e) {
            System.out.println("Client error: " + e.getMessage());
            e.printStackTrace();
        }
    }
}