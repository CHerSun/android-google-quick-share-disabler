package local.quicksharekeeper;

import android.app.job.JobParameters;
import android.app.job.JobService;
import android.util.Log;

/** Does the check and finishes at once; no worker thread is needed. */
public final class FixJob extends JobService {
    @Override
    public boolean onStartJob(JobParameters params) {
        Log.i(Fix.TAG, "job " + params.getJobId());
        Fix.apply(this);
        Watch.startService(this);
        return false;
    }

    @Override
    public boolean onStopJob(JobParameters params) {
        return false;
    }
}
