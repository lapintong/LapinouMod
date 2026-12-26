package local.lapinoumod;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.SharedPreferences;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.graphics.Color;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.net.ConnectivityManager;
import android.net.LinkAddress;
import android.net.LinkProperties;
import android.os.Bundle;
import android.os.Environment;
import android.os.StatFs;
import android.provider.Settings;
import android.text.format.DateFormat;
import android.text.format.Formatter;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.GridLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.net.Inet4Address;
import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.Date;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/** Plain home page: clock, device info, installed TV apps, settings. No ads; it goes online only for the weather. */
public class HomeActivity extends Activity {
    private static final int COLUMNS = 5;
    private static final String KEY_HIDDEN = "hidden";
    /** Amazon's shopping app only sells things, so it starts hidden. */
    private static final Set<String> HIDDEN_BY_DEFAULT =
            Collections.singleton("com.amazon.shoptv.firetv.client");


    private SharedPreferences prefs;
    private TextView clock;
    private TextView info;
    private TextView nowWeather;
    private LinearLayout days;
    private SkyView sky;
    private Weather weather;
    private GridLayout apps;
    private TextView hiddenLabel;
    private View hiddenCard;
    private boolean showHidden;
    private String shownApps = "";
    private AlertDialog startupQuestion;

    private final BroadcastReceiver tick = new BroadcastReceiver() {
        @Override public void onReceive(Context context, Intent intent) {
            updateInfo();
            weather.refresh();
        }
    };

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        prefs = Mod.prefs(this);
        setContentView(buildPage());
        weather = new Weather(prefs, new Weather.Listener() {
            @Override public void onForecast(JSONObject forecast, String place) {
                showForecast(forecast, place);
            }
        });
    }

    @Override protected void onDestroy() {
        weather.close();
        if (startupQuestion != null) startupQuestion.dismiss();
        super.onDestroy();
    }

    @Override protected void onStart() {
        super.onStart();
        IntentFilter filter = new IntentFilter(Intent.ACTION_TIME_TICK);
        filter.addAction(Intent.ACTION_TIME_CHANGED);
        filter.addAction(Intent.ACTION_TIMEZONE_CHANGED);
        registerReceiver(tick, filter);
        showHidden = false;
        updateInfo();
        listApps(false);
        weather.refresh();
        if (!Mod.isEnabled(this)) {
            startActivity(new Intent(this, ModActivity.class));
            finish();
        } else if (Mod.startupApp(this) == null) {
            chooseStartup();
        }
    }

    @Override public void onWindowFocusChanged(boolean focused) {
        super.onWindowFocusChanged(focused);
        if (focused) ModService.homePageShown();
    }

    @Override protected void onResume() {
        super.onResume();
        ModService.homePageShown();
    }

    @Override protected void onStop() {
        unregisterReceiver(tick);
        super.onStop();
    }

    /** This is the home page, so Back has nowhere to go. */
    @Override public void onBackPressed() { }

    private View buildPage() {
        LinearLayout page = new LinearLayout(this);
        page.setOrientation(LinearLayout.VERTICAL);
        page.setPadding(dp(48), dp(27), dp(48), dp(27));
        page.setClipToPadding(false);
        page.setClipChildren(false);

        LinearLayout header = new LinearLayout(this);
        header.setGravity(Gravity.CENTER_VERTICAL);
        clock = text(34, Color.WHITE);
        info = text(14, 0xFFB0B8C0);
        info.setGravity(Gravity.END);
        header.addView(clock, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));
        header.addView(info);
        page.addView(header);

        LinearLayout forecast = new LinearLayout(this);
        forecast.setGravity(Gravity.CENTER_VERTICAL);
        forecast.setPadding(0, dp(8), 0, 0);
        nowWeather = text(20, Color.WHITE);
        days = new LinearLayout(this);
        forecast.addView(nowWeather, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));
        forecast.addView(days);
        page.addView(forecast);

        page.addView(heading("Apps"));
        apps = new GridLayout(this);
        apps.setColumnCount(COLUMNS);
        apps.setClipChildren(false);
        page.addView(apps);

        page.addView(heading("Fire TV"));
        GridLayout tools = new GridLayout(this);
        tools.setColumnCount(COLUMNS);
        tools.setClipChildren(false);
        tools.addView(tool("My Fire TV", new Intent(Settings.ACTION_DEVICE_INFO_SETTINGS)));
        tools.addView(tool("Get apps", new Intent(Intent.ACTION_MAIN)
                .setClassName("com.amazon.venezia", "com.amazon.venezia.grid.AppsGridLauncherActivity")));
        tools.addView(tool("Manage apps", new Intent(Settings.ACTION_APPLICATION_SETTINGS)));
        tools.addView(tool("Network", new Intent(Settings.ACTION_WIFI_SETTINGS)));
        tools.addView(tool("Remotes & Bluetooth", new Intent(Intent.ACTION_MAIN).setClassName(
                "com.amazon.tv.settings.v2",
                "com.amazon.tv.settings.v2.tv.controllers_bluetooth_devices.ControllersAndBluetoothActivity")));
        tools.addView(tool("All settings", new Intent(Settings.ACTION_SETTINGS)));
        View startup = card(label("Startup app"));
        startup.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                chooseStartup();
            }
        });
        tools.addView(startup);
        tools.addView(tool("LapinouMod", new Intent(this, ModActivity.class)));
        View place = card(label("Weather location"));
        place.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                chooseLocation();
            }
        });
        tools.addView(place);
        hiddenLabel = label("Hidden apps");
        hiddenCard = card(hiddenLabel);
        hiddenCard.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                showHidden = !showHidden;
                listApps(true);
            }
        });
        tools.addView(hiddenCard);
        page.addView(tools);

        ScrollView scroll = new ScrollView(this);
        scroll.setVerticalScrollBarEnabled(false);
        scroll.setClipChildren(false);
        scroll.addView(page);
        FrameLayout root = new FrameLayout(this);
        sky = new SkyView(this);
        root.addView(sky);
        root.addView(scroll);
        return root;
    }

    /** Asked on the first start, and again from the Startup app tile. */
    private void chooseStartup() {
        if (startupQuestion != null && startupQuestion.isShowing()) return;
        final List<ResolveInfo> found = tvApps();
        final String current = Mod.startupApp(this);
        String[] names = new String[found.size() + 1];
        names[0] = "None, stay on this home page";
        int checked = Mod.HOME_PAGE.equals(current) ? 0 : -1;
        for (int i = 0; i < found.size(); i++) {
            names[i + 1] = found.get(i).loadLabel(getPackageManager()).toString();
            if (found.get(i).activityInfo.packageName.equals(current)) checked = i + 1;
        }
        AlertDialog.Builder question = new AlertDialog.Builder(this)
                .setTitle("Which app should open when your Fire TV starts?")
                .setSingleChoiceItems(names, checked, new DialogInterface.OnClickListener() {
                    @Override public void onClick(DialogInterface dialog, int which) {
                        setStartup(which == 0 ? null : found.get(which - 1));
                        dialog.dismiss();
                    }
                })
                .setCancelable(current != null);
        if (current != null) question.setNegativeButton("Cancel", null);
        startupQuestion = question.show();
    }

    private void setStartup(ResolveInfo app) {
        Mod.setStartupApp(this, app == null ? Mod.HOME_PAGE : app.activityInfo.packageName);
        String result = app == null ? "Your Fire TV will start on this page"
                : app.loadLabel(getPackageManager()) + " will open when your Fire TV starts or wakes";
        Toast.makeText(this, result, Toast.LENGTH_LONG).show();
        listApps(true);
    }

    private void showForecast(JSONObject forecast, String place) {
        try {
            JSONObject now = forecast.getJSONObject("current");
            int code = now.getInt("weather_code");
            nowWeather.setText(place + "   " + Math.round(now.getDouble("temperature_2m")) + "\u00B0C   "
                    + Weather.describe(code));
            sky.setWeather(code, now.optInt("is_day", 1) == 1);
            JSONObject daily = forecast.getJSONObject("daily");
            JSONArray dates = daily.getJSONArray("time");
            days.removeAllViews();
            for (int i = 0; i < dates.length(); i++) {
                Date date = new SimpleDateFormat("yyyy-MM-dd", Locale.ROOT).parse(dates.getString(i));
                TextView day = text(13, Color.WHITE);
                day.setGravity(Gravity.CENTER);
                day.setPadding(dp(16), 0, 0, 0);
                day.setText(DateFormat.format("EEE", date) + "\n"
                        + Weather.describe(daily.getJSONArray("weather_code").getInt(i)) + "\n"
                        + Math.round(daily.getJSONArray("temperature_2m_max").getDouble(i)) + "\u00B0 / "
                        + Math.round(daily.getJSONArray("temperature_2m_min").getDouble(i)) + "\u00B0");
                days.addView(day);
            }
        } catch (JSONException | ParseException e) {
            nowWeather.setText("");
            days.removeAllViews();
        }
    }

    private void chooseLocation() {
        final EditText town = new EditText(this);
        town.setSingleLine();
        town.setHint("Town");
        new AlertDialog.Builder(this)
                .setTitle("Weather location")
                .setMessage("Now: " + weather.placeName()
                        + (weather.isCustom() ? " (chosen by you)" : " (detected automatically)"))
                .setView(town)
                .setPositiveButton("Search", new DialogInterface.OnClickListener() {
                    @Override public void onClick(DialogInterface dialog, int which) {
                        String text = town.getText().toString().trim();
                        if (!text.isEmpty()) findTown(text);
                    }
                })
                .setNeutralButton("Detect automatically", new DialogInterface.OnClickListener() {
                    @Override public void onClick(DialogInterface dialog, int which) {
                        weather.setAutomatic();
                    }
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void findTown(String text) {
        weather.search(text, new Weather.SearchListener() {
            @Override public void onPlaces(final List<Weather.Place> places, boolean failed) {
                if (isFinishing()) return;
                if (places.isEmpty()) {
                    Toast.makeText(HomeActivity.this,
                            failed ? "Could not search, try again" : "No town found", Toast.LENGTH_LONG).show();
                    return;
                }
                String[] names = new String[places.size()];
                for (int i = 0; i < names.length; i++) names[i] = places.get(i).name + ", " + places.get(i).detail;
                new AlertDialog.Builder(HomeActivity.this)
                        .setTitle("Choose a town")
                        .setItems(names, new DialogInterface.OnClickListener() {
                            @Override public void onClick(DialogInterface dialog, int which) {
                                weather.setCustom(places.get(which));
                            }
                        })
                        .show();
            }
        });
    }

    private void updateInfo() {
        Date now = new Date();
        clock.setText(DateFormat.getTimeFormat(this).format(now) + "   "
                + DateFormat.format("EEEE d MMMM", now));
        long free = new StatFs(Environment.getDataDirectory().getPath()).getAvailableBytes();
        info.setText(network() + "\n" + Formatter.formatFileSize(this, free) + " free");
    }

    private String network() {
        ConnectivityManager manager = getSystemService(ConnectivityManager.class);
        LinkProperties link = manager.getLinkProperties(manager.getActiveNetwork());
        if (link != null) {
            for (LinkAddress address : link.getLinkAddresses()) {
                if (address.getAddress() instanceof Inet4Address) {
                    return "Connected, " + address.getAddress().getHostAddress();
                }
            }
        }
        return "No network";
    }

    private Set<String> hidden() {
        return new HashSet<>(prefs.getStringSet(KEY_HIDDEN, HIDDEN_BY_DEFAULT));
    }

    private List<ResolveInfo> tvApps() {
        final PackageManager pm = getPackageManager();
        final String startup = Mod.startupApp(this);
        List<ResolveInfo> found = new ArrayList<>();
        for (ResolveInfo app : pm.queryIntentActivities(
                new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LEANBACK_LAUNCHER), 0)) {
            if (!getPackageName().equals(app.activityInfo.packageName)) found.add(app);
        }
        Collections.sort(found, new Comparator<ResolveInfo>() {
            @Override public int compare(ResolveInfo a, ResolveInfo b) {
                int byRank = Integer.compare(rank(a, startup), rank(b, startup));
                return byRank != 0 ? byRank
                        : a.loadLabel(pm).toString().compareToIgnoreCase(b.loadLabel(pm).toString());
            }
        });
        return found;
    }

    private void listApps(boolean force) {
        List<ResolveInfo> found = tvApps();

        Set<String> hidden = hidden();
        List<ResolveInfo> visible = new ArrayList<>();
        StringBuilder signature = new StringBuilder().append(showHidden).append(hidden);
        int hiddenCount = 0;
        for (ResolveInfo app : found) {
            String pkg = app.activityInfo.packageName;
            if (hidden.contains(pkg)) {
                hiddenCount++;
                if (!showHidden) continue;
            }
            visible.add(app);
            signature.append(pkg).append(',');
        }
        // Rebuilding moves the focus, so only do it when the list has changed.
        if (!force && signature.toString().equals(shownApps)) return;
        shownApps = signature.toString();
        apps.removeAllViews();
        for (ResolveInfo app : visible) apps.addView(appCard(app, hidden));
        hiddenLabel.setText(showHidden ? "Done" : "Hidden apps (" + hiddenCount + ")");
        hiddenCard.setVisibility(hiddenCount > 0 ? View.VISIBLE : View.GONE);
        if (apps.getChildCount() > 0) apps.getChildAt(0).requestFocus();
    }

    /** The startup app first, then apps the owner installed, then the ones Amazon ships. */
    private static int rank(ResolveInfo app, String startup) {
        if (app.activityInfo.packageName.equals(startup)) return 0;
        return (app.activityInfo.applicationInfo.flags & ApplicationInfo.FLAG_SYSTEM) == 0 ? 1 : 2;
    }

    private View appCard(final ResolveInfo app, final Set<String> hidden) {
        PackageManager pm = getPackageManager();
        final String pkg = app.activityInfo.packageName;
        final String name = app.loadLabel(pm).toString();
        Drawable banner = app.activityInfo.loadBanner(pm);
        View content;
        if (banner != null) {
            ImageView image = new ImageView(this);
            image.setImageDrawable(banner);
            boolean wide = banner.getIntrinsicWidth() >= banner.getIntrinsicHeight() * 1.6f;
            image.setScaleType(wide ? ImageView.ScaleType.CENTER_CROP : ImageView.ScaleType.FIT_CENTER);
            content = image;
        } else {
            LinearLayout column = new LinearLayout(this);
            column.setOrientation(LinearLayout.VERTICAL);
            column.setGravity(Gravity.CENTER);
            ImageView icon = new ImageView(this);
            icon.setImageDrawable(app.loadIcon(pm));
            column.addView(icon, new LinearLayout.LayoutParams(dp(40), dp(40)));
            column.addView(label(name), new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
            content = column;
        }
        View card = card(content);
        card.setContentDescription(name);
        if (hidden.contains(pkg)) card.setAlpha(0.5f);
        final Intent open = new Intent(Intent.ACTION_MAIN)
                .addCategory(Intent.CATEGORY_LEANBACK_LAUNCHER)
                .setClassName(pkg, app.activityInfo.name);
        card.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                open(open);
            }
        });
        card.setOnLongClickListener(new View.OnLongClickListener() {
            @Override public boolean onLongClick(View v) {
                appMenu(app, pkg, name);
                return true;
            }
        });
        return card;
    }

    private void appMenu(final ResolveInfo app, final String pkg, final String name) {
        final boolean isHidden = hidden().contains(pkg);
        String[] choices = {"Open when the Fire TV starts", isHidden ? "Show on this page" : "Hide from this page"};
        new AlertDialog.Builder(this)
                .setTitle(name)
                .setItems(choices, new DialogInterface.OnClickListener() {
                    @Override public void onClick(DialogInterface dialog, int which) {
                        if (which == 0) {
                            setStartup(app);
                            return;
                        }
                        Set<String> changed = hidden();
                        if (isHidden) changed.remove(pkg); else changed.add(pkg);
                        prefs.edit().putStringSet(KEY_HIDDEN, changed).apply();
                        listApps(true);
                    }
                })
                .show();
    }

    private View tool(String name, final Intent intent) {
        View card = card(label(name));
        card.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                open(intent);
            }
        });
        return card;
    }

    private void open(Intent intent) {
        String action = intent.getAction();
        boolean onAmazonPage = Settings.ACTION_SETTINGS.equals(action) || (intent.getComponent() != null
                && "com.amazon.venezia".equals(intent.getComponent().getPackageName()));
        if (onAmazonPage) ModService.allowAmazonPage();
        if (Settings.ACTION_SETTINGS.equals(action)) {
            Toast.makeText(this, "Hold the Home button to come back", Toast.LENGTH_LONG).show();
        }
        try {
            startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
        } catch (RuntimeException e) {
            Toast.makeText(this, "This could not be opened", Toast.LENGTH_SHORT).show();
        }
    }

    private View card(View content) {
        final FrameLayout card = new FrameLayout(this);
        final GradientDrawable back = new GradientDrawable();
        back.setColor(0xCC1B232B);
        back.setCornerRadius(dp(6));
        card.setBackground(back);
        card.setClipToOutline(true);
        card.addView(content, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        final GradientDrawable ring = new GradientDrawable();
        ring.setCornerRadius(dp(6));
        ring.setStroke(dp(3), Color.WHITE);
        card.setFocusable(true);
        card.setClickable(true);
        card.setOnFocusChangeListener(new View.OnFocusChangeListener() {
            @Override public void onFocusChange(View v, boolean focused) {
                card.setForeground(focused ? ring : null);
                float scale = focused ? 1.06f : 1f;
                card.animate().scaleX(scale).scaleY(scale).setDuration(100).start();
            }
        });
        GridLayout.LayoutParams params = new GridLayout.LayoutParams();
        params.width = dp(160);
        params.height = dp(90);
        params.setMargins(0, 0, dp(12), dp(14));
        card.setLayoutParams(params);
        return card;
    }

    private TextView heading(String value) {
        TextView view = text(16, 0xFFB0B8C0);
        view.setText(value);
        view.setPadding(0, dp(14), 0, dp(10));
        return view;
    }

    private TextView label(String value) {
        TextView view = text(15, Color.WHITE);
        view.setText(value);
        view.setGravity(Gravity.CENTER);
        view.setPadding(dp(6), dp(4), dp(6), dp(4));
        return view;
    }

    private TextView text(int sp, int color) {
        TextView view = new TextView(this);
        view.setTextSize(sp);
        view.setTextColor(color);
        return view;
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }
}