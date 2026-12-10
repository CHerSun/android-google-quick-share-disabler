package local.quicksharekeeper;

import android.content.Context;
import android.content.Intent;
import android.database.ContentObserver;
import android.net.Uri;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;
import android.util.Log;

/** Undoes a rewrite immediately, for as long as the process is not frozen. */
final class Watch {
    private static ContentObserver observer;

    private Watch() {}

    /** Starts the service that keeps the process alive; allowed only after certain system events. */
    static void startService(Context context) {
        try {
            context.startService(new Intent(context, WatchService.class));
        } catch (RuntimeException e) {
            Log.w(Fix.TAG, "cannot start the watch service from here: " + e);
        }
    }

    static synchronized void start(Context context) {
        if (observer != null) return;
        final Context app = context.getApplicationContext();
        ContentObserver created = new ContentObserver(new Handler(Looper.getMainLooper())) {
            @Override
            public void onChange(boolean selfChange, Uri uri) {
                Fix.apply(app);
            }
        };
        try {
            app.getContentResolver()
                    .registerContentObserver(Settings.Secure.getUriFor(Fix.KEY), false, created);
            observer = created;
        } catch (RuntimeException e) {
            Log.w(Fix.TAG, "cannot observe " + Fix.KEY + ": " + e);
        }
    }
}
