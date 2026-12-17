package dev.megajarvis.netflixkeybridge;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.util.Log;

/** Passes the Shield's Netflix-button broadcast on to QuickBars MJ as remote key 199 (BUTTON_12). */
public class NetflixKeyReceiver extends BroadcastReceiver {
    private static final String QUICKBARS = "dev.trooped.tvquickbars";
    private static final String ACTION_REMOTE_KEY = "dev.trooped.tvquickbars.ACTION_REMOTE_KEY";
    private static final int KEYCODE_BUTTON_12 = 199;

    @Override
    public void onReceive(Context context, Intent intent) {
        Log.i("QBKEY", "bridge: Netflix key, power_on=" + intent.getBooleanExtra("power_on", false));
        Intent out = new Intent(ACTION_REMOTE_KEY)
                .setPackage(QUICKBARS)
                .putExtra("keyCode", KEYCODE_BUTTON_12)
                .addFlags(Intent.FLAG_RECEIVER_FOREGROUND | Intent.FLAG_INCLUDE_STOPPED_PACKAGES);
        context.sendBroadcast(out);
    }
}
