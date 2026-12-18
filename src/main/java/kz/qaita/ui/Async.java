package kz.qaita.ui;
import javax.swing.*;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutionException;
import java.util.function.Consumer;

public final class Async {
    private Async(){}
    // doInBackground: JDBC, іздеу, сақтау; done: тек EDT-де интерфейсті өзгерту.
    public static <T> SwingWorker<T,Void> run(Callable<T> task, Consumer<T> success, Consumer<Throwable> error){
        if(!SwingUtilities.isEventDispatchThread())throw new IllegalStateException("EDT қажет");
        SwingWorker<T,Void> worker=new SwingWorker<>(){
            @Override protected T doInBackground()throws Exception{return task.call();}
            @Override protected void done(){
                try{success.accept(get());}
                catch(InterruptedException e){Thread.currentThread().interrupt();error.accept(e);}
                catch(ExecutionException e){error.accept(e.getCause());}
                catch(RuntimeException e){error.accept(e);}
            }
        };
        worker.execute();return worker;
    }
}
