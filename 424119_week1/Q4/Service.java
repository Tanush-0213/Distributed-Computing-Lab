import java.rmi.Remote;
import java.rmi.RemoteException;

public interface Service extends Remote {
    int registerExplorer() throws RemoteException;
    String move(int explorerId, String direction) throws RemoteException;

    String disconnect(int explorerId) throws RemoteException;

    String getGrid() throws RemoteException;

    String getSharedLog() throws RemoteException;

    boolean isMissionComplete() throws RemoteException;
}