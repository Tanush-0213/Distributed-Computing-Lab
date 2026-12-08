import java.rmi.Remote;
import java.rmi.RemoteException;

public interface Service extends Remote {
    String submitGuess(String playerName, String guess) throws RemoteException;
    String getStatus() throws RemoteException;
    boolean isGameOver() throws RemoteException;
}