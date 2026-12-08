import java.rmi.Remote;
import java.rmi.RemoteException;

public interface Service extends Remote{
    char registerPlayer() throws RemoteException;

    String makeMove(char player, int row, int col) throws RemoteException;

    String getBoard() throws RemoteException;

    String getStatus() throws RemoteException;

    boolean isGameOver() throws RemoteException;
}
