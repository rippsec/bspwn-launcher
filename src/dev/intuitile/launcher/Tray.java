package dev.intuitile.launcher;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.media.AudioManager;
import android.net.ConnectivityManager;
import android.net.NetworkInfo;
import android.os.BatteryManager;
import android.provider.Settings;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextClock;
import android.widget.TextView;

/**
 * The launcher's own status line for fullscreen mode: time on the left; ringer,
 * unread apps, network and battery on the right. The middle stays empty for a
 * camera notch.
 */
final class Tray extends LinearLayout {
    private final Theme theme;
    private final TextView icons, percent;
    private int battery = -1;
    private boolean plugged, listening;
    private int unread;

    private final BroadcastReceiver changes = new BroadcastReceiver() {
        @Override public void onReceive(Context c, Intent i) {
            if (Intent.ACTION_BATTERY_CHANGED.equals(i.getAction())) read(i);
            draw();
        }
    };

    Tray(Context c, Theme theme) {
        super(c);
        this.theme = theme;
        setGravity(Gravity.CENTER_VERTICAL);
        setPadding(theme.dp(16), 0, theme.dp(16), 0);

        TextClock time = new TextClock(c);
        time.setFormat24Hour("HH:mm");
        time.setFormat12Hour("h:mm");
        style(time);
        addView(time);
        addView(new View(c), new LayoutParams(0, 1, 1));
        icons = new TextView(c);
        style(icons);
        icons.setTypeface(theme.icons);
        icons.setTextSize(16);
        addView(icons);
        percent = new TextView(c);
        style(percent);
        percent.setPadding(theme.dp(8), 0, 0, 0);
        addView(percent);
    }

    void start() {
        IntentFilter f = new IntentFilter(Intent.ACTION_BATTERY_CHANGED);
        f.addAction(ConnectivityManager.CONNECTIVITY_ACTION);
        f.addAction(Intent.ACTION_AIRPLANE_MODE_CHANGED);
        f.addAction(AudioManager.RINGER_MODE_CHANGED_ACTION);
        // the battery state is sticky: it is handed back right away
        Intent now = getContext().registerReceiver(changes, f);
        listening = true;
        if (now != null && Intent.ACTION_BATTERY_CHANGED.equals(now.getAction())) read(now);
        draw();
    }

    void stop() {
        if (listening) getContext().unregisterReceiver(changes);
        listening = false;
    }

    void unread(int apps) {
        unread = apps;
        draw();
    }

    private void read(Intent i) {
        int level = i.getIntExtra(BatteryManager.EXTRA_LEVEL, -1);
        int scale = i.getIntExtra(BatteryManager.EXTRA_SCALE, -1);
        battery = level < 0 || scale <= 0 ? -1 : level * 100 / scale;
        plugged = i.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0) != 0;
    }

    private void draw() {
        Context c = getContext();
        StringBuilder s = new StringBuilder();
        int ringer = ((AudioManager) c.getSystemService(Context.AUDIO_SERVICE)).getRingerMode();
        if (ringer == AudioManager.RINGER_MODE_SILENT) add(s, 984449);
        if (ringer == AudioManager.RINGER_MODE_VIBRATE) add(s, 984422);
        if (unread > 0) add(s, 983194);
        NetworkInfo net = ((ConnectivityManager) c.getSystemService(Context.CONNECTIVITY_SERVICE))
                .getActiveNetworkInfo();
        if (Settings.Global.getInt(c.getContentResolver(), Settings.Global.AIRPLANE_MODE_ON, 0) != 0) {
            add(s, 983069);
        }
        if (net == null || !net.isConnected()) add(s, 984490);
        else add(s, net.getType() == ConnectivityManager.TYPE_WIFI ? 984489 : 984226);
        if (battery >= 0) s.append("  ").append(Format.batteryIcon(battery, plugged));
        icons.setText(s);
        percent.setText(battery < 0 ? "" : battery + "%");
    }

    private static void add(StringBuilder s, int glyph) {
        if (s.length() > 0) s.append("  ");
        s.append(Format.glyph(glyph));
    }

    private void style(TextView v) {
        v.setTypeface(theme.mono);
        v.setTextSize(14);
        v.setTextColor(theme.fg);
        theme.style(v);
    }
}
