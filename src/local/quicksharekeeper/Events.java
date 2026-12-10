package local.quicksharekeeper;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.util.Log;

/** Runs on boot and whenever a package is added or updated. */
public final class Events extends BroadcastReceiver {
    private static final String PLAY_SERVICES = "com.google.android.gms";

    @Override
    public void onReceive(Context context, Intent intent) {
        String action = intent.getAction();
        Uri data = intent.getData();
        boolean boot = Intent.ACTION_BOOT_COMPLETED.equals(action);
        boolean playServicesChanged = data != null && PLAY_SERVICES.equals(data.getSchemeSpecificPart());
        boolean exercise = "local.quicksharekeeper.BURST".equals(action);
        if (action == null || (!boot && !playServicesChanged
                && !"local.quicksharekeeper.START".equals(action) && !exercise)) return;
        Log.i(Fix.TAG, "event " + action + " " + data);
        Fix.apply(context);
        Jobs.ensurePeriodic(context);
        Watch.startService(context);
        if (boot || playServicesChanged || exercise) Jobs.burst(context);
    }
}
