package local.lapinoumod;

import android.content.SharedPreferences;
import android.net.Uri;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Forecast from open-meteo.com. The place is the one the owner picked, or else the
 * approximate place of the internet connection according to geojs.io.
 */
class Weather {
    interface Listener { void onForecast(JSONObject forecast, String place); }
    interface SearchListener { void onPlaces(List<Place> places, boolean failed); }

    static class Place {
        final String name;
        final String detail;
        final double lat;
        final double lon;
        Place(String name, String detail, double lat, double lon) {
            this.name = name;
            this.detail = detail;
            this.lat = lat;
            this.lon = lon;
        }
    }

    private static final String TAG = "LapinouModWeather";
    private static final long FORECAST_AGE_MS = 30 * 60_000L;
    private static final long RETRY_MS = 60_000L;
    private static final long AUTO_PLACE_AGE_MS = 24 * 3_600_000L;

    private final SharedPreferences prefs;
    private final Listener listener;
    private final Handler main = new Handler(Looper.getMainLooper());
    private final ExecutorService worker = Executors.newSingleThreadExecutor();
    private long lastTry;

    Weather(SharedPreferences prefs, Listener listener) {
        this.prefs = prefs;
        this.listener = listener;
    }

    boolean isCustom() {
        return prefs.getBoolean("place_custom", false);
    }

    String placeName() {
        return prefs.getString("place_name", "");
    }

    void setCustom(Place place) {
        savePlace(place, true);
        prefs.edit().remove("forecast").remove("forecast_at").apply();
        lastTry = 0;
        refresh();
    }

    void setAutomatic() {
        prefs.edit().putBoolean("place_custom", false).remove("place_at")
                .remove("forecast").remove("forecast_at").apply();
        lastTry = 0;
        refresh();
    }

    /** Shows the saved forecast at once and fetches a new one when it is old. */
    void refresh() {
        String saved = prefs.getString("forecast", null);
        if (saved != null) {
            try {
                listener.onForecast(new JSONObject(saved), placeName());
            } catch (JSONException e) {
                prefs.edit().remove("forecast").apply();
            }
        }
        long now = System.currentTimeMillis();
        long age = now - prefs.getLong("forecast_at", 0);
        boolean fresh = saved != null && age >= 0 && age < FORECAST_AGE_MS;
        if (fresh || (now >= lastTry && now - lastTry < RETRY_MS)) return;
        lastTry = now;
        worker.execute(new Runnable() {
            @Override public void run() {
                fetch();
            }
        });
    }

    void search(final String text, final SearchListener result) {
        worker.execute(new Runnable() {
            @Override public void run() {
                final List<Place> places = new ArrayList<>();
                boolean failed = false;
                try {
                    JSONArray found = get("https://geocoding-api.open-meteo.com/v1/search?count=8&format=json&language="
                            + Locale.getDefault().getLanguage() + "&name=" + Uri.encode(text)).optJSONArray("results");
                    for (int i = 0; found != null && i < found.length(); i++) {
                        JSONObject p = found.getJSONObject(i);
                        String region = p.optString("admin1");
                        String country = p.optString("country");
                        places.add(new Place(p.getString("name"),
                                region.isEmpty() ? country : region + ", " + country,
                                p.getDouble("latitude"), p.getDouble("longitude")));
                    }
                } catch (IOException | JSONException e) {
                    Log.w(TAG, "Search failed", e);
                    failed = true;
                }
                final boolean searchFailed = failed;
                main.post(new Runnable() {
                    @Override public void run() {
                        result.onPlaces(places, searchFailed);
                    }
                });
            }
        });
    }

    void close() {
        worker.shutdownNow();
    }

    private void fetch() {
        try {
            long now = System.currentTimeMillis();
            long age = now - prefs.getLong("place_at", 0);
            if (!isCustom() && (age < 0 || age > AUTO_PLACE_AGE_MS)) {
                JSONObject found = get("https://get.geojs.io/v1/ip/geo.json");
                String city = found.optString("city");
                Place place = new Place(city.isEmpty() ? found.optString("country") : city, "",
                        Double.parseDouble(found.getString("latitude")),
                        Double.parseDouble(found.getString("longitude")));
                if (isCustom()) return;
                savePlace(place, false);
            }
            String lat = prefs.getString("place_lat", "");
            String lon = prefs.getString("place_lon", "");
            final JSONObject forecast = get("https://api.open-meteo.com/v1/forecast?latitude=" + lat
                    + "&longitude=" + lon + "&current=temperature_2m,weather_code,is_day"
                    + "&daily=weather_code,temperature_2m_max,temperature_2m_min"
                    + "&timezone=auto&forecast_days=5");
            forecast.getJSONObject("current");
            // The place may have been changed while this was loading.
            if (!lat.equals(prefs.getString("place_lat", "")) || !lon.equals(prefs.getString("place_lon", ""))) return;
            prefs.edit().putString("forecast", forecast.toString()).putLong("forecast_at", now).apply();
            main.post(new Runnable() {
                @Override public void run() {
                    listener.onForecast(forecast, placeName());
                }
            });
        } catch (IOException | JSONException | NumberFormatException e) {
            Log.w(TAG, "No forecast", e);
        }
    }

    private void savePlace(Place place, boolean custom) {
        prefs.edit().putBoolean("place_custom", custom).putString("place_name", place.name)
                .putString("place_lat", String.format(Locale.ROOT, "%.2f", place.lat))
                .putString("place_lon", String.format(Locale.ROOT, "%.2f", place.lon))
                .putLong("place_at", System.currentTimeMillis()).commit();
    }

    private static JSONObject get(String address) throws IOException, JSONException {
        HttpURLConnection link = (HttpURLConnection) new URL(address).openConnection();
        link.setConnectTimeout(10_000);
        link.setReadTimeout(10_000);
        link.setRequestProperty("User-Agent", "LapinouMod");
        try (InputStream in = link.getInputStream()) {
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            byte[] chunk = new byte[8192];
            for (int n; (n = in.read(chunk)) > 0; ) out.write(chunk, 0, n);
            return new JSONObject(out.toString("UTF-8"));
        } finally {
            link.disconnect();
        }
    }

    static String describe(int code) {
        if (code == 0) return "Clear";
        if (code <= 2) return "Partly cloudy";
        if (code == 3) return "Cloudy";
        if (code == 45 || code == 48) return "Fog";
        if (code <= 57) return "Drizzle";
        if (code <= 67) return "Rain";
        if (code <= 77) return "Snow";
        if (code <= 82) return "Showers";
        if (code <= 86) return "Snow showers";
        return "Thunderstorm";
    }
}