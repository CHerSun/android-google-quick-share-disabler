package local.quicksharekeeper;

import android.content.ComponentName;
import android.content.Context;
import android.app.job.JobInfo;
import android.app.job.JobScheduler;
import android.util.Log;

import java.util.concurrent.TimeUnit;

/** Safety net for when no process of this app is alive to see the rewrite. */
final class Jobs {
    private static final int PERIODIC_ID = 1;
    /** How long after a boot or a Play services update to check again. */
    private static final long[] DELAYS_MS = {
            20_000L, 120_000L, 300_000L, 600_000L, 900_000L, 1_500_000L, 2_400_000L, 3_600_000L
    };

    private Jobs() {}

    /** One check every ~15 minutes; persisted, so it survives reboots on its own. */
    static void ensurePeriodic(Context context) {
        JobScheduler scheduler = scheduler(context);
        if (scheduler == null || scheduler.getPendingJob(PERIODIC_ID) != null) return;
        try {
            scheduler.schedule(new JobInfo.Builder(PERIODIC_ID, new ComponentName(context, FixJob.class))
                    .setPeriodic(TimeUnit.MINUTES.toMillis(15), TimeUnit.MINUTES.toMillis(5))
                    .setPersisted(true)
                    .build());
        } catch (RuntimeException e) {
            Log.w(Fix.TAG, "cannot schedule the periodic job: " + e);
        }
    }

    /** A few one-shot checks spread over the hour in which Play services is expected to rewrite. */
    static void burst(Context context) {
        JobScheduler scheduler = scheduler(context);
        if (scheduler == null) return;
        ComponentName jobService = new ComponentName(context, FixJob.class);
        for (int i = 0; i < DELAYS_MS.length; i++) {
            long delay = DELAYS_MS[i];
            try {
                scheduler.schedule(new JobInfo.Builder(100 + i, jobService)
                        .setMinimumLatency(delay)
                        .setOverrideDeadline(delay + 60_000L)
                        .build());
            } catch (RuntimeException e) {
                Log.w(Fix.TAG, "cannot schedule job in " + delay + " ms: " + e);
            }
        }
    }

    private static JobScheduler scheduler(Context context) {
        Object service = context.getSystemService(Context.JOB_SCHEDULER_SERVICE);
        return service instanceof JobScheduler ? (JobScheduler) service : null;
    }
}
