package local.quicksharekeeper;

import android.app.Service;
import android.content.Intent;
import android.os.IBinder;

/**
 * A plain started service, no notification. It exists only to keep the process out of the
 * "cached" state, because a cached process is frozen and its ContentObserver never fires.
 */
public final class WatchService extends Service {
    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        Watch.start(this);
        return START_STICKY;
    }

    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }
}
