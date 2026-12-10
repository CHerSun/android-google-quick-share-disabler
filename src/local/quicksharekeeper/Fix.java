package local.quicksharekeeper;

import android.content.ContentResolver;
import android.content.Context;
import android.os.UserManager;
import android.provider.Settings;
import android.util.Log;

/** Points the setting back at a class that does not exist, so the share sheet drops the card. */
final class Fix {
    static final String TAG = "QuickShareKeeper";
    static final String KEY = "nearby_sharing_component";
    static final String WANT = "com.google.android.gms/com.google.android.gms.nearby.sharing.DisabledByUser";

    private Fix() {}

    /** Returns true when the value was wrong and has been rewritten. */
    static boolean apply(Context context) {
        ContentResolver resolver = context.getContentResolver();
        try {
            UserManager users = (UserManager) context.getSystemService(Context.USER_SERVICE);
            // Secure settings cannot be written before the first unlock after a boot.
            if (users != null && !users.isUserUnlocked()) return false;
            String current = Settings.Secure.getString(resolver, KEY);
            if (WANT.equals(current)) return false;
            Settings.Secure.putString(resolver, KEY, WANT);
            Log.i(TAG, "restored " + KEY + ", it was " + current);
            return true;
        } catch (RuntimeException e) {
            Log.w(TAG, "cannot write " + KEY + ": " + e);
            return false;
        }
    }
}
