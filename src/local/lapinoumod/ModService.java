package local.lapinoumod;

import android.accessibilityservice.AccessibilityService;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.graphics.PixelFormat;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.util.Log;
import android.view.View;
import android.view.WindowManager;
import android.view.accessibility.AccessibilityEvent;

/**
 * Replaces Amazon's home page with ours, and opens the startup app on wake.
 *
 * Fire OS 7 holds back every app start for a few seconds after a Home press, so a plain
 * cover hides Amazon's page until ours is allowed to open.
 */
public class ModService extends AccessibilityService {
    private static final String AMAZON_HOME = "com.amazon.tv.launcher";
    private static final String AMAZON_HOME_PAGE = "com.amazon.tv.launcher.ui.HomeActivity_vNext";
    private static final String QUICK_PANEL_7 = "com.amazon.tv.settings.v2.hud.HudActivity";
    private static final String QUICK_PANEL_8 = "com.amazon.tv.quicksettings.ui";
    private static final long WAKE_DELAY_MS = 700;
    private static final long COVER_LIMIT_MS = 7000;

    private static ModService running;

    private final Handler handler = new Handler(Looper.getMainLooper());
    /** Amazon's page was asked for, so leave it alone until the owner is back in an app. */
    private boolean amazonAllowed;
    private boolean amazonInFront;
    /** The Hold-Home panel was the last thing opened, so what it leads to was asked for. */
    private boolean fromPanel;
    private boolean waking;
    private long openedAt;
    private View cover;

    private final Runnable uncover = new Runnable() {
        @Override public void run() {
            if (cover == null) return;
            getSystemService(WindowManager.class).removeView(cover);
            cover = null;
        }
    };
    private final Runnable wake = new Runnable() {
        @Override public void run() {
            waking = false;
            if (Mod.isEnabled(ModService.this)) Mod.openStartup(ModService.this);
        }
    };
    private final BroadcastReceiver screen = new BroadcastReceiver() {
        @Override public void onReceive(Context context, Intent intent) {
            handler.removeCallbacks(wake);
            amazonAllowed = false;
            fromPanel = false;
            waking = Intent.ACTION_SCREEN_ON.equals(intent.getAction());
            if (waking) handler.postDelayed(wake, WAKE_DELAY_MS);
        }
    };

    @Override protected void onServiceConnected() {
        running = this;
        IntentFilter filter = new IntentFilter(Intent.ACTION_SCREEN_ON);
        filter.addAction(Intent.ACTION_SCREEN_OFF);
        registerReceiver(screen, filter);
        Log.i(Mod.TAG, "Service connected");
    }

    @Override public boolean onUnbind(Intent intent) {
        if (running == this) {
            running = null;
            unregisterReceiver(screen);
        }
        handler.removeCallbacksAndMessages(null);
        uncover.run();
        return false;
    }

    @Override public void onAccessibilityEvent(AccessibilityEvent event) {
        if (!Mod.isEnabled(this) || event.getPackageName() == null || event.getClassName() == null) return;
        String pkg = event.getPackageName().toString();
        String page = event.getClassName().toString();
        if (page.equals(AMAZON_HOME_PAGE)) {
            amazonInFront = true;
            if (fromPanel) amazonAllowed = true;
            fromPanel = false;
            if (!amazonAllowed && !waking) openHomePage();
        } else if (page.equals(QUICK_PANEL_7) || pkg.equals(QUICK_PANEL_8)) {
            if (amazonInFront && amazonAllowed) {
                amazonAllowed = false;
                openHomePage();
            } else {
                fromPanel = true;
            }
        } else if (page.startsWith(getPackageName() + ".")) {
            leftAmazon();
        } else if (!pkg.equals(AMAZON_HOME) && !pkg.equals(getPackageName())
                && getPackageManager().getLeanbackLaunchIntentForPackage(pkg) != null) {
            leftAmazon();
        }
    }

    @Override public void onInterrupt() { }

    private void leftAmazon() {
        amazonInFront = false;
        amazonAllowed = false;
        fromPanel = false;
    }

    private void openHomePage() {
        long now = SystemClock.elapsedRealtime();
        if (cover != null && now - openedAt < COVER_LIMIT_MS) return;
        openedAt = now;
        cover();
        startActivity(new Intent(this, HomeActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
    }

    private void cover() {
        handler.removeCallbacks(uncover);
        if (cover == null) {
            cover = new View(this);
            cover.setBackgroundColor(0xFF10151A);
            WindowManager.LayoutParams params = new WindowManager.LayoutParams(
                    WindowManager.LayoutParams.MATCH_PARENT, WindowManager.LayoutParams.MATCH_PARENT,
                    WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
                    WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE | WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE
                            | WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
                    PixelFormat.OPAQUE);
            getSystemService(WindowManager.class).addView(cover, params);
        }
        handler.postDelayed(uncover, COVER_LIMIT_MS);
    }

    /** Called by the home page once it is on screen. */
    static void homePageShown() {
        if (running == null) return;
        running.leftAmazon();
        running.handler.removeCallbacks(running.uncover);
        running.handler.postDelayed(running.uncover, 150);
    }

    /** Called just before the owner opens something that lives on Amazon's page. */
    static void allowAmazonPage() {
        if (running != null) running.amazonAllowed = true;
    }
}