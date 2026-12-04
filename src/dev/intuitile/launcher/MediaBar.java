package dev.intuitile.launcher;

import android.content.ActivityNotFoundException;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.graphics.Typeface;
import android.media.AudioManager;
import android.media.MediaMetadata;
import android.media.session.MediaController;
import android.media.session.MediaSessionManager;
import android.media.session.PlaybackState;
import android.os.SystemClock;
import android.provider.Settings;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;
import java.util.ArrayList;
import java.util.List;

/**
 * Title and previous / play / next for whatever is playing. Blank (but keeping
 * its height, so nothing else moves) when there is no media session.
 */
final class MediaBar extends LinearLayout {
    private final MediaSessionManager sessions;
    private final ComponentName listener;
    private final TextView title, previous, play, next;
    private final LinearLayout buttons, progress;
    private final TextView elapsed, total;
    private final SeekBar bar;
    private final Runnable tick = this::drawProgress;
    private final List<MediaController> watched = new ArrayList<>();
    private MediaController current;
    private boolean listening;
    private final boolean symbols;
    private final Theme theme;
    private final String playText, pauseText;

    private final MediaController.Callback changed = new MediaController.Callback() {
        @Override public void onPlaybackStateChanged(PlaybackState state) { draw(); }
        @Override public void onMetadataChanged(MediaMetadata metadata) { draw(); }
        @Override public void onSessionDestroyed() { draw(); }
    };

    private final MediaSessionManager.OnActiveSessionsChangedListener list = this::watch;

    MediaBar(Context c, Theme theme) {
        super(c);
        this.theme = theme;
        Typeface font = theme.mono;
        int fg = theme.fg, dim = theme.dim, line = theme.line;
        String style = c.getSharedPreferences("ui", Context.MODE_PRIVATE)
                .getString("mediaIcons", SettingsMenu.MEDIA_ICONS[0]);
        symbols = style.equals("symbols");
        boolean boxed = style.equals("boxed");
        pauseText = symbols ? Format.glyph(0xF03E4) : boxed ? "[||]" : "||";
        playText = symbols ? Format.glyph(0xF040A) : boxed ? "[ >]" : ">";
        setOrientation(VERTICAL);
        sessions = (MediaSessionManager) c.getSystemService(Context.MEDIA_SESSION_SERVICE);
        listener = new ComponentName(c, MediaAccess.class);

        title = label(font, 14, dim);
        title.setEllipsize(TextUtils.TruncateAt.END);
        title.setSingleLine(true);
        addView(title, new LayoutParams(-1, dp(28)));

        progress = new LinearLayout(c);
        progress.setGravity(Gravity.CENTER_VERTICAL);
        elapsed = label(font, 12, dim);
        total = label(font, 12, dim);
        int[] ends = theme.barColours();
        bar = new SeekBar(c, ends[0], ends[1]);
        LayoutParams middle = new LayoutParams(0, -1, 1);
        middle.leftMargin = middle.rightMargin = dp(10);
        progress.addView(elapsed);
        progress.addView(bar, middle);
        progress.addView(total);
        addView(progress, new LayoutParams(-1, dp(32)));
        bar.listener = fraction -> {
            long duration = duration();
            if (current == null || duration <= 0) return;
            current.getTransportControls().seekTo((long) (fraction * duration));
        };

        buttons = new LinearLayout(c);
        buttons.setGravity(Gravity.CENTER);
        Typeface keys = symbols ? theme.icons : font;
        int size = symbols ? 26 : 18;
        previous = label(keys, size, fg);
        play = label(keys, size, fg);
        next = label(keys, size, fg);
        previous.setText(symbols ? Format.glyph(0xF04AE) : boxed ? "[<<]" : "<<");
        next.setText(symbols ? Format.glyph(0xF04AD) : boxed ? "[>>]" : ">>");
        previous.setContentDescription("Previous");
        next.setContentDescription("Next");
        for (TextView b : new TextView[] {previous, play, next}) {
            buttons.addView(b, new LayoutParams(dp(80), dp(48)));
        }
        addView(buttons, new LayoutParams(-1, dp(48)));

        previous.setOnClickListener(v -> {
            if (current != null) current.getTransportControls().skipToPrevious();
            else key(KeyEvent.KEYCODE_MEDIA_PREVIOUS);
        });
        next.setOnClickListener(v -> {
            if (current != null) current.getTransportControls().skipToNext();
            else key(KeyEvent.KEYCODE_MEDIA_NEXT);
        });
        play.setOnClickListener(v -> {
            if (current == null) {
                key(KeyEvent.KEYCODE_MEDIA_PLAY);
                return;
            }
            if (playing(current)) current.getTransportControls().pause();
            else current.getTransportControls().play();
        });
        title.setOnClickListener(v -> openPlayer());
    }

    /** Like a headset button: Android hands it to the player used last, if any. */
    private void key(int code) {
        AudioManager audio = (AudioManager) getContext().getSystemService(Context.AUDIO_SERVICE);
        audio.dispatchMediaKeyEvent(new KeyEvent(KeyEvent.ACTION_DOWN, code));
        audio.dispatchMediaKeyEvent(new KeyEvent(KeyEvent.ACTION_UP, code));
    }

    /** Call when the launcher becomes visible. */
    void start() {
        if (!allowed(getContext())) {
            watch(null);
            buttons.setVisibility(INVISIBLE);
            progress.setVisibility(INVISIBLE);
            title.setText("tap to enable media controls");
            title.setVisibility(VISIBLE);
            return;
        }
        sessions.addOnActiveSessionsChangedListener(list, listener);
        listening = true;
        watch(sessions.getActiveSessions(listener));
    }

    /** Call when the launcher is hidden: nothing runs in the background. */
    void stop() {
        if (listening) sessions.removeOnActiveSessionsChangedListener(list);
        listening = false;
        removeCallbacks(tick);
        for (MediaController c : watched) c.unregisterCallback(changed);
        watched.clear();
        current = null;
    }

    static boolean allowed(Context c) {
        ComponentName listener = new ComponentName(c, MediaAccess.class);
        String enabled = Settings.Secure.getString(
                c.getContentResolver(), "enabled_notification_listeners");
        if (enabled == null) return false;
        for (String name : enabled.split(":")) {
            if (listener.equals(ComponentName.unflattenFromString(name))) return true;
        }
        return false;
    }

    private void watch(List<MediaController> found) {
        for (MediaController c : watched) c.unregisterCallback(changed);
        watched.clear();
        if (found != null) watched.addAll(found);
        for (MediaController c : watched) c.registerCallback(changed);
        draw();
    }

    private static boolean playing(MediaController c) {
        PlaybackState s = c.getPlaybackState();
        return s != null && (s.getState() == PlaybackState.STATE_PLAYING
                || s.getState() == PlaybackState.STATE_BUFFERING);
    }

    /** The session that is playing, or else the most recent one. */
    private void draw() {
        current = watched.isEmpty() ? null : watched.get(0);
        for (MediaController c : watched) {
            if (playing(c)) {
                current = c;
                break;
            }
        }
        title.setVisibility(VISIBLE);
        buttons.setVisibility(VISIBLE);
        if (current == null) {
            title.setText("nothing is playing");
            play.setText(playText);
            play.setContentDescription("Play");
            drawProgress();
            return;
        }

        MediaMetadata m = current.getMetadata();
        CharSequence song = m == null ? null : m.getText(MediaMetadata.METADATA_KEY_TITLE);
        CharSequence artist = m == null ? null : m.getText(MediaMetadata.METADATA_KEY_ARTIST);
        if (TextUtils.isEmpty(song)) song = appName(current.getPackageName());
        title.setText(TextUtils.isEmpty(artist) ? song : song + " - " + artist);
        play.setText(playing(current) ? pauseText : playText);
        play.setContentDescription(playing(current) ? "Pause" : "Play");
        drawProgress();
    }

    private long duration() {
        MediaMetadata m = current == null ? null : current.getMetadata();
        return m == null ? 0 : m.getLong(MediaMetadata.METADATA_KEY_DURATION);
    }

    /** Hidden for live streams and players that report no length. Ticks only while playing. */
    private void drawProgress() {
        removeCallbacks(tick);
        long duration = duration();
        PlaybackState s = current == null ? null : current.getPlaybackState();
        if (duration <= 0 || s == null || s.getPosition() < 0) {
            progress.setVisibility(INVISIBLE);
            return;
        }
        progress.setVisibility(VISIBLE);
        boolean moving = s.getState() == PlaybackState.STATE_PLAYING;
        long at = Format.position(s.getPosition(), moving ? s.getPlaybackSpeed() : 0,
                SystemClock.elapsedRealtime() - s.getLastPositionUpdateTime(), duration);
        elapsed.setText(Format.time(at));
        total.setText(Format.time(duration));
        bar.show((float) at / duration);
        if (moving && listening) postDelayed(tick, 1000);
    }

    private CharSequence appName(String pkg) {
        try {
            return getContext().getPackageManager().getApplicationLabel(
                    getContext().getPackageManager().getApplicationInfo(pkg, 0));
        } catch (android.content.pm.PackageManager.NameNotFoundException e) {
            return pkg;
        }
    }

    /** Tapping the title opens the player, or the access settings if not yet allowed. */
    private void openPlayer() {
        Intent i = !allowed(getContext())
                ? new Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)
                : current == null ? null
                : getContext().getPackageManager().getLaunchIntentForPackage(current.getPackageName());
        if (i == null) return;
        try {
            getContext().startActivity(i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
        } catch (ActivityNotFoundException e) {
            Toast.makeText(getContext(), "Cannot open: " + e.getMessage(), Toast.LENGTH_LONG).show();
        }
    }

    private TextView label(Typeface font, int sp, int color) {
        TextView v = new TextView(getContext());
        v.setTypeface(font);
        theme.style(v);
        v.setTextSize(sp);
        v.setTextColor(color);
        v.setGravity(Gravity.CENTER);
        return v;
    }

    private int dp(int v) {
        return Math.round(v * getResources().getDisplayMetrics().density);
    }
}
