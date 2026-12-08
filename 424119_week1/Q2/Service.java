import java.rmi.Remote;
import java.rmi.RemoteException;

public interface Service extends Remote {
    int registerPlayer() throws RemoteException;

    String makeMove(int playerId, int pileIndex, int count) throws RemoteException;

    String getPiles() throws RemoteException;

    String getStatus() throws RemoteException;

    boolean isGameOver() throws RemoteException;
}