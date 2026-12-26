package local.lapinoumod;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

public class BootReceiver extends BroadcastReceiver {
    @Override public void onReceive(Context context, Intent intent) {
        if (!Intent.ACTION_BOOT_COMPLETED.equals(intent.getAction()) || !Mod.isEnabled(context)) return;
        // Some Fire OS builds forget accessibility services when they restart.
        Mod.setService(context, true);
        Mod.openStartup(context);
    }
}