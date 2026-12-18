package kz.qaita;
import kz.qaita.ui.Async;
import javax.swing.SwingUtilities;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicBoolean;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class SwingWorkerTest {
    @Test void taskRunsOffEdtAndInterfaceRemainsResponsive() throws Exception {
        CountDownLatch workerStarted=new CountDownLatch(1),releaseWorker=new CountDownLatch(1),edtProbe=new CountDownLatch(1),finished=new CountDownLatch(1);
        AtomicBoolean offEdt=new AtomicBoolean(),doneOnEdt=new AtomicBoolean(),success=new AtomicBoolean();
        SwingUtilities.invokeAndWait(()->Async.run(()->{
            offEdt.set(!SwingUtilities.isEventDispatchThread());workerStarted.countDown();
            if(!releaseWorker.await(5,TimeUnit.SECONDS))throw new TimeoutException();
            return 42;
        },value->{doneOnEdt.set(SwingUtilities.isEventDispatchThread());success.set(value==42);finished.countDown();},
        error->finished.countDown()));
        try{
            assertTrue(workerStarted.await(3,TimeUnit.SECONDS));
            SwingUtilities.invokeLater(edtProbe::countDown);
            assertTrue(edtProbe.await(3,TimeUnit.SECONDS),"EDT blocked");
        }finally{releaseWorker.countDown();}
        assertTrue(finished.await(4,TimeUnit.SECONDS));assertTrue(offEdt.get());assertTrue(doneOnEdt.get());assertTrue(success.get());
    }
}
