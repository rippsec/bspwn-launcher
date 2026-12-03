package dev.bspwn.launcher;

import android.app.AlertDialog;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.SharedPreferences;
import android.graphics.Typeface;
import android.os.BatteryManager;
import android.view.Gravity;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.util.Locale;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

/**
 * Battery and current weather on one line. The city is typed by the user (no
 * location permission). Weather comes from open-meteo.com and is fetched only
 * when the launcher is shown and the last reading is older than MAX_AGE.
 */
final class StatusRow extends LinearLayout {
    private static final long MAX_AGE = 30 * 60 * 1000;
    private static final long TOO_OLD = 3 * 60 * 60 * 1000;

    private final SharedPreferences prefs;
    private final TextView batteryIcon, battery, weatherIcon, weather;
    private boolean listening, fetching;

    private final BroadcastReceiver power = new BroadcastReceiver() {
        @Override public void onReceive(Context c, Intent i) { drawBattery(i); }
    };

    StatusRow(Context c, Typeface font, int color) {
        super(c);
        setGravity(Gravity.CENTER);
        prefs = c.getSharedPreferences("weather", Context.MODE_PRIVATE);
        Typeface icons = Typeface.createFromAsset(c.getAssets(), "icons.ttf");
        batteryIcon = label(icons, color);
        battery = label(font, color);
        weatherIcon = label(icons, color);
        weather = label(font, color);
        batteryIcon.setTextSize(18);
        weatherIcon.setTextSize(18);
        // Icon glyphs are drawn wider than their advance, and a TextView clips at its
        // padding: use a wider box with no padding instead.
        int box = Math.round(32 * getResources().getDisplayMetrics().density);
        batteryIcon.setPadding(0, 0, 0, 0);
        weatherIcon.setPadding(0, 0, 0, 0);
        batteryIcon.setMinWidth(box);
        weatherIcon.setMinWidth(box);
        battery.setPadding(0, 0, box / 4, 0);
        weather.setPadding(0, 0, 0, 0);
        addView(batteryIcon);
        addView(battery);
        TextView separator = label(font, color);
        separator.setText("|");
        addView(separator);
        addView(weatherIcon);
        addView(weather);
        weather.setOnClickListener(v -> askCity());
        weatherIcon.setOnClickListener(v -> askCity());
    }

    void start() {
        Intent now = getContext().registerReceiver(power, new IntentFilter(Intent.ACTION_BATTERY_CHANGED));
        listening = true;
        if (now != null) drawBattery(now);
        drawWeather();
        refresh();
    }

    void stop() {
        if (listening) getContext().unregisterReceiver(power);
        listening = false;
    }

    private void drawBattery(Intent i) {
        int level = i.getIntExtra(BatteryManager.EXTRA_LEVEL, -1);
        int scale = i.getIntExtra(BatteryManager.EXTRA_SCALE, -1);
        if (level < 0 || scale <= 0) {
            batteryIcon.setText("");
            battery.setText("bat ?");
            return;
        }
        boolean plugged = i.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0) != 0;
        int percent = level * 100 / scale;
        batteryIcon.setText(Format.batteryIcon(percent, plugged));
        battery.setText(percent + "%");
    }

    private void drawWeather() {
        weatherIcon.setText("");
        weather.setContentDescription(null);
        if (!prefs.contains("city")) {
            weather.setText("set city");
            return;
        }
        long age = System.currentTimeMillis() - prefs.getLong("at", 0);
        if (!prefs.contains("temp") || age > TOO_OLD) {
            weather.setText(fetching ? "weather..." : "no weather");
            return;
        }
        int code = prefs.getInt("code", -1);
        String degrees = Math.round(prefs.getFloat("temp", 0)) + "\u00b0C";
        weatherIcon.setText(Format.skyIcon(code));
        weather.setText(degrees);
        weather.setContentDescription(degrees + " " + Format.sky(code));
    }

    private void refresh() {
        if (fetching || !prefs.contains("city")) return;
        if (System.currentTimeMillis() - prefs.getLong("at", 0) < MAX_AGE) return;
        fetching = true;
        drawWeather();
        String lat = prefs.getString("lat", ""), lon = prefs.getString("lon", "");
        new Thread(() -> {
            try {
                JSONObject now = get("https://api.open-meteo.com/v1/forecast?latitude=" + lat
                        + "&longitude=" + lon + "&current=temperature_2m,weather_code")
                        .getJSONObject("current");
                float temp = (float) now.getDouble("temperature_2m");
                int code = now.getInt("weather_code");
                post(() -> {
                    fetching = false;
                    // the city may have been changed while this was loading
                    if (lat.equals(prefs.getString("lat", ""))) {
                        prefs.edit().putFloat("temp", temp).putInt("code", code)
                                .putLong("at", System.currentTimeMillis()).apply();
                    }
                    drawWeather();
                    refresh();
                });
            } catch (IOException | JSONException e) {
                post(() -> {
                    fetching = false;
                    drawWeather();
                    toast("Weather failed: " + e.getMessage());
                });
            }
        }).start();
    }

    private void askCity() {
        EditText input = new EditText(getContext());
        input.setSingleLine(true);
        input.setHint("City name");
        input.setText(prefs.getString("city", ""));
        new AlertDialog.Builder(getContext())
                .setTitle("Weather city")
                .setMessage("Sent to open-meteo.com to look up the weather.")
                .setView(input)
                .setPositiveButton("OK", (d, w) -> findCity(input.getText().toString().trim()))
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void findCity(String name) {
        if (name.isEmpty()) return;
        new Thread(() -> {
            try {
                JSONArray results = get("https://geocoding-api.open-meteo.com/v1/search?count=1&name="
                        + URLEncoder.encode(name, "UTF-8")).optJSONArray("results");
                if (results == null || results.length() == 0) {
                    post(() -> toast("No city called \"" + name + "\". Try the city name alone."));
                    return;
                }
                JSONObject city = results.getJSONObject(0);
                String found = city.getString("name");
                String where = found + ", " + city.optString("admin1") + " " + city.optString("country_code");
                String lat = String.format(Locale.ROOT, "%.2f", city.getDouble("latitude"));
                String lon = String.format(Locale.ROOT, "%.2f", city.getDouble("longitude"));
                post(() -> {
                    prefs.edit().clear().putString("city", found)
                            .putString("lat", lat).putString("lon", lon).apply();
                    toast("Weather for " + where);
                    drawWeather();
                    refresh();
                });
            } catch (IOException | JSONException e) {
                post(() -> toast("City lookup failed: " + e.getMessage()));
            }
        }).start();
    }

    private static JSONObject get(String address) throws IOException, JSONException {
        HttpURLConnection c = (HttpURLConnection) new URL(address).openConnection();
        c.setConnectTimeout(10_000);
        c.setReadTimeout(10_000);
        try (InputStream in = c.getInputStream()) {
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            byte[] buffer = new byte[4096];
            for (int n; (n = in.read(buffer)) > 0; ) out.write(buffer, 0, n);
            return new JSONObject(out.toString("UTF-8"));
        } finally {
            c.disconnect();
        }
    }

    private void toast(String message) {
        Toast.makeText(getContext(), message, Toast.LENGTH_LONG).show();
    }

    private TextView label(Typeface font, int color) {
        TextView v = new TextView(getContext());
        v.setTypeface(font);
        v.setTextSize(14);
        v.setTextColor(color);
        v.setGravity(Gravity.CENTER);
        float d = getResources().getDisplayMetrics().density;
        v.setPadding((int) (8 * d), 0, (int) (8 * d), 0);
        v.setMinHeight((int) (40 * d));
        return v;
    }
}
