package local.lapinoumod;

import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.provider.Settings;
import android.text.TextUtils;
import android.util.Log;

import java.util.ArrayList;
import java.util.List;

/** The mod's settings: whether it is on, and which app opens at startup. */
final class Mod {
    static final String TAG = "LapinouMod";
    /** Stored as the startup app when the owner wants to stay on the home page. */
    static final String HOME_PAGE = "";
    private static final String KEY_ENABLED = "enabled";
    private static final String KEY_STARTUP = "startup_app";

    private Mod() { }

    static SharedPreferences prefs(Context context) {
        return context.getSharedPreferences("home", Context.MODE_PRIVATE);
    }

    static boolean isEnabled(Context context) {
        return prefs(context).getBoolean(KEY_ENABLED, true);
    }

    static void setEnabled(Context context, boolean enabled) {
        prefs(context).edit().putBoolean(KEY_ENABLED, enabled).commit();
        setService(context, enabled);
    }

    /** Null until the owner has chosen. */
    static String startupApp(Context context) {
        return prefs(context).getString(KEY_STARTUP, null);
    }

    static void setStartupApp(Context context, String pkg) {
        prefs(context).edit().putString(KEY_STARTUP, pkg).commit();
    }

    static Intent launchIntent(Context context, String pkg) {
        PackageManager pm = context.getPackageManager();
        Intent intent = pm.getLeanbackLaunchIntentForPackage(pkg);
        return intent != null ? intent : pm.getLaunchIntentForPackage(pkg);
    }

    /** Opens the chosen app. Without a choice, or if it was removed, opens the home page, which asks. */
    static void openStartup(Context context) {
        String pkg = startupApp(context);
        Intent intent = TextUtils.isEmpty(pkg) ? null : launchIntent(context, pkg);
        if (intent == null) {
            if (!TextUtils.isEmpty(pkg)) prefs(context).edit().remove(KEY_STARTUP).commit();
            intent = new Intent(context, HomeActivity.class);
        }
        Log.i(TAG, "Startup: " + intent.getComponent());
        context.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
    }

    static void openAmazonHome(Context context) {
        context.startActivity(new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
    }

    static boolean isServiceOn(Context context) {
        return services(context).contains(new ComponentName(context, ModService.class));
    }

    /**
     * Adds or removes this app's accessibility service and leaves other services alone.
     * Without the permission from the installer the service stays on but does nothing while the mod is off.
     */
    static boolean setService(Context context, boolean on) {
        ComponentName own = new ComponentName(context, ModService.class);
        List<ComponentName> services = services(context);
        if (services.contains(own) == on) return true;
        if (on) services.add(own); else services.remove(own);
        List<String> names = new ArrayList<>();
        for (ComponentName name : services) names.add(name.flattenToString());
        try {
            Settings.Secure.putString(context.getContentResolver(),
                    Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES, TextUtils.join(":", names));
            Settings.Secure.putInt(context.getContentResolver(),
                    Settings.Secure.ACCESSIBILITY_ENABLED, names.isEmpty() ? 0 : 1);
            return true;
        } catch (SecurityException e) {
            Log.w(TAG, "No permission to change the accessibility service");
            return false;
        }
    }

    private static List<ComponentName> services(Context context) {
        List<ComponentName> found = new ArrayList<>();
        String value = Settings.Secure.getString(context.getContentResolver(),
                Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES);
        if (value == null) return found;
        for (String entry : value.split(":")) {
            ComponentName name = ComponentName.unflattenFromString(entry);
            if (name != null) found.add(name);
        }
        return found;
    }
}