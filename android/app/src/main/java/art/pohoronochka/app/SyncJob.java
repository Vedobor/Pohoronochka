package art.pohoronochka.app;
import android.app.job.*;
import java.util.concurrent.*;
public class SyncJob extends JobService {
 private ExecutorService worker;
 @Override public boolean onStartJob(JobParameters params){worker=Executors.newSingleThreadExecutor();worker.execute(()->{SourceRepository.refresh(this);jobFinished(params,false);worker.shutdown();});return true;}
 @Override public boolean onStopJob(JobParameters params){if(worker!=null)worker.shutdownNow();return true;}
}
