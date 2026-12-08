import java.rmi.Remote;
import java.rmi.RemoteException;

public interface WorkerService extends Remote{
    int[] evaluateRange(String secret, String guess, int startIdx, int endIdx) throws RemoteException;
}