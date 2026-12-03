package dev.bspwn.launcher;

import android.app.Activity;
import android.content.ActivityNotFoundException;
import android.content.BroadcastReceiver;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.SharedPreferences;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.StateListDrawable;
import android.net.Uri;
import android.os.Bundle;
import android.provider.MediaStore;
import android.text.Editable;
import android.text.TextUtils;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputMethodManager;
import android.widget.AbsListView;
import android.widget.AdapterView;
import android.widget.BaseAdapter;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.TextClock;
import android.widget.TextView;
import android.widget.Toast;
import java.text.Collator;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

public final class Main extends Activity {
    private static final int BG = 0xff111214, FG = 0xffe6e3dd, DIM = 0xff808080,
            LINE = 0xff55575e, PRESS = 0xff22242a;

    private static final class App {
        final String label, id;
        App(String label, String id) { this.label = label; this.id = id; }
    }

    private final List<App> apps = new ArrayList<>();
    private final List<App> shown = new ArrayList<>();
    private Typeface mono;
    private SharedPreferences prefs;
    private Pins pins;
    private Pager pager;
    private LinearLayout pinned;
    private TextView dots;
    private EditText search;
    private ListView list;
    private BaseAdapter adapter;

    private final BroadcastReceiver packages = new BroadcastReceiver() {
        @Override public void onReceive(Context c, Intent i) { loadApps(); }
    };

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        mono = Typeface.createFromAsset(getAssets(), "mono.ttf");
        prefs = getSharedPreferences("launcher", MODE_PRIVATE);

        LinearLayout root = column();
        root.setBackgroundColor(BG);
        pager = new Pager(this);
        pager.addView(homePage());
        pager.addView(appsPage());
        pager.listener = page -> {
            drawDots(page);
            if (page == 0) resetDrawer();
        };
        root.addView(pager, new LinearLayout.LayoutParams(-1, 0, 1));
        dots = text("", 14, DIM);
        dots.setGravity(Gravity.CENTER);
        dots.setPadding(0, dp(8), 0, dp(12));
        root.addView(dots);
        drawDots(0);
        setContentView(root);

        IntentFilter f = new IntentFilter();
        f.addAction(Intent.ACTION_PACKAGE_ADDED);
        f.addAction(Intent.ACTION_PACKAGE_REMOVED);
        f.addAction(Intent.ACTION_PACKAGE_CHANGED);
        f.addDataScheme("package");
        registerReceiver(packages, f);
        loadApps();
    }

    @Override protected void onDestroy() {
        unregisterReceiver(packages);
        super.onDestroy();
    }

    /** Home button while the launcher is already in front. */
    @Override protected void onNewIntent(Intent i) {
        super.onNewIntent(i);
        pager.show(0, true);
        resetDrawer();
    }

    @Override protected void onStop() {
        super.onStop();
        pager.show(0, false);
        resetDrawer();
    }

    /** A launcher never exits: back returns to the clock. */
    @Override public void onBackPressed() {
        pager.show(0, true);
    }

    private View homePage() {
        LinearLayout page = column();
        page.setPadding(dp(32), 0, dp(32), 0);
        page.addView(new View(this), new LinearLayout.LayoutParams(-1, 0, 2));
        page.addView(clock("HH:mm", "h:mm", 56, FG));
        page.addView(clock("EEE, MMM d", "EEE, MMM d", 16, DIM));
        page.addView(new View(this), new LinearLayout.LayoutParams(-1, 0, 3));
        pinned = column();
        pinned.setShowDividers(LinearLayout.SHOW_DIVIDER_MIDDLE);
        GradientDrawable divider = new GradientDrawable();
        divider.setColor(LINE);
        divider.setSize(-1, dp(1));
        pinned.setDividerDrawable(divider);
        GradientDrawable box = new GradientDrawable();
        box.setStroke(dp(1), LINE);
        pinned.setBackground(box);
        pinned.setPadding(dp(1), dp(1), dp(1), dp(1));
        page.addView(pinned);
        page.addView(new View(this), new LinearLayout.LayoutParams(-1, 0, 2));
        return page;
    }

    private View appsPage() {
        LinearLayout page = column();
        search = new EditText(this);
        search.setTypeface(mono);
        search.setTextSize(20);
        search.setTextColor(FG);
        search.setHintTextColor(DIM);
        search.setHint("All Apps  ⌕");
        search.setBackground(null);
        search.setSingleLine(true);
        search.setPadding(dp(24), dp(18), dp(24), dp(14));
        search.setImeOptions(EditorInfo.IME_ACTION_GO | EditorInfo.IME_FLAG_NO_EXTRACT_UI);
        search.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int a, int b, int c) {}
            @Override public void onTextChanged(CharSequence s, int a, int b, int c) {}
            @Override public void afterTextChanged(Editable s) { filter(); }
        });
        search.setOnEditorActionListener((v, action, event) -> {
            if (!shown.isEmpty()) launch(shown.get(0));
            return true;
        });
        page.addView(search);
        View rule = new View(this);
        rule.setBackgroundColor(LINE);
        page.addView(rule, new LinearLayout.LayoutParams(-1, dp(1)));

        adapter = new BaseAdapter() {
            @Override public int getCount() { return shown.size(); }
            @Override public Object getItem(int i) { return shown.get(i); }
            @Override public long getItemId(int i) { return i; }
            @Override public View getView(int i, View old, ViewGroup parent) {
                TextView row = old != null ? (TextView) old : row();
                row.setText(shown.get(i).label);
                return row;
            }
        };
        list = new ListView(this);
        list.setAdapter(adapter);
        list.setDivider(null);
        list.setSelector(pressable());
        list.setVerticalScrollBarEnabled(false);
        list.setOnItemClickListener((AdapterView<?> p, View v, int i, long id) -> launch(shown.get(i)));
        list.setOnItemLongClickListener((p, v, i, id) -> {
            togglePin(shown.get(i));
            return true;
        });
        list.setOnScrollListener(new AbsListView.OnScrollListener() {
            @Override public void onScrollStateChanged(AbsListView v, int s) {
                if (s == SCROLL_STATE_TOUCH_SCROLL) hideKeyboard();
            }
            @Override public void onScroll(AbsListView v, int a, int b, int c) {}
        });
        page.addView(list, new LinearLayout.LayoutParams(-1, 0, 1));
        return page;
    }

    /** Reading every label is slow on old phones, so it happens off the UI thread. */
    private void loadApps() {
        new Thread(() -> {
            PackageManager pm = getPackageManager();
            Intent main = new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER);
            List<App> found = new ArrayList<>();
            for (ResolveInfo r : pm.queryIntentActivities(main, 0)) {
                if (r.activityInfo.packageName.equals(getPackageName())) continue;
                ComponentName name = new ComponentName(r.activityInfo.packageName, r.activityInfo.name);
                found.add(new App(r.loadLabel(pm).toString(), name.flattenToString()));
            }
            Collator order = Collator.getInstance();
            Collections.sort(found, new Comparator<App>() {
                @Override public int compare(App a, App b) { return order.compare(a.label, b.label); }
            });
            runOnUiThread(() -> {
                apps.clear();
                apps.addAll(found);
                if (!prefs.contains("pins")) seedPins();
                pins = new Pins(prefs.getString("pins", ""));
                // forget apps that were uninstalled, so their slots free up
                for (String id : new ArrayList<>(pins.ids())) {
                    if (find(id) == null && !installed(id)) pins.remove(id);
                }
                savePins();
                filter();
            });
        }).start();
    }

    /** First run: pin the phone's own dialer, messages, camera and so on. */
    private void seedPins() {
        Intent[] wanted = {
                new Intent(Intent.ACTION_DIAL),
                new Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:")),
                new Intent(MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA),
                new Intent(Intent.ACTION_VIEW, Uri.parse("http://example.com")),
                Intent.makeMainSelectorActivity(Intent.ACTION_MAIN, Intent.CATEGORY_APP_MUSIC),
                Intent.makeMainSelectorActivity(Intent.ACTION_MAIN, Intent.CATEGORY_APP_GALLERY),
        };
        Pins first = new Pins("");
        for (Intent i : wanted) {
            App app = pick(i);
            if (app != null) first.add(app.id);
        }
        prefs.edit().putString("pins", first.save()).apply();
    }

    /** The default app for an intent, or else the first preinstalled one that handles it. */
    private App pick(Intent i) {
        PackageManager pm = getPackageManager();
        List<ResolveInfo> candidates = new ArrayList<>();
        ResolveInfo preferred = pm.resolveActivity(i, PackageManager.MATCH_DEFAULT_ONLY);
        if (preferred != null) candidates.add(preferred);
        for (ResolveInfo r : pm.queryIntentActivities(i, 0)) {
            if ((r.activityInfo.applicationInfo.flags & ApplicationInfo.FLAG_SYSTEM) != 0) candidates.add(r);
        }
        for (ResolveInfo r : candidates) {
            for (App a : apps) {
                if (a.id.startsWith(r.activityInfo.packageName + "/")) return a;
            }
        }
        return null;
    }

    private App find(String id) {
        for (App a : apps) if (a.id.equals(id)) return a;
        return null;
    }

    /** True for apps that are only disabled or being updated: keep their pin. */
    private boolean installed(String id) {
        ComponentName name = ComponentName.unflattenFromString(id);
        if (name == null) return false;
        try {
            getPackageManager().getPackageInfo(name.getPackageName(), 0);
            return getPackageManager().getLaunchIntentForPackage(name.getPackageName()) == null;
        } catch (PackageManager.NameNotFoundException gone) {
            return false;
        }
    }

    private void filter() {
        String q = search.getText().toString().trim().toLowerCase(Locale.getDefault());
        shown.clear();
        for (App a : apps) {
            if (q.isEmpty() || a.label.toLowerCase(Locale.getDefault()).contains(q)) shown.add(a);
        }
        adapter.notifyDataSetChanged();
    }

    private void drawPins() {
        pinned.removeAllViews();
        for (int i = 0; i < Pins.MAX; i++) {
            App app = i < pins.ids().size() ? find(pins.ids().get(i)) : null;
            TextView row = row();
            row.setBackground(pressable());
            if (app == null) {
                row.setText("+");
                row.setTextColor(LINE);
                row.setOnClickListener(v -> pager.show(1, true));
            } else {
                row.setText(app.label);
                row.setOnClickListener(v -> launch(app));
                row.setOnLongClickListener(v -> {
                    togglePin(app);
                    return true;
                });
            }
            pinned.addView(row, new LinearLayout.LayoutParams(-1, dp(48)));
        }
    }

    private void togglePin(App app) {
        if (pins == null) return;
        String message;
        if (pins.has(app.id)) {
            pins.remove(app.id);
            message = "Unpinned " + app.label;
        } else if (pins.add(app.id)) {
            message = "Pinned " + app.label;
        } else {
            message = "Home is full: long-press a pinned app to unpin it";
        }
        savePins();
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show();
    }

    private void savePins() {
        prefs.edit().putString("pins", pins.save()).apply();
        drawPins();
    }

    private void launch(App app) {
        hideKeyboard();
        Intent i = new Intent(Intent.ACTION_MAIN)
                .addCategory(Intent.CATEGORY_LAUNCHER)
                .setComponent(ComponentName.unflattenFromString(app.id))
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED);
        try {
            startActivity(i);
        } catch (ActivityNotFoundException | SecurityException e) {
            Toast.makeText(this, "Cannot open " + app.label + ": " + e.getMessage(), Toast.LENGTH_LONG).show();
        }
    }

    private void resetDrawer() {
        hideKeyboard();
        search.setText("");
        search.clearFocus();
        list.setSelection(0);
    }

    private void hideKeyboard() {
        ((InputMethodManager) getSystemService(INPUT_METHOD_SERVICE))
                .hideSoftInputFromWindow(search.getWindowToken(), 0);
    }

    private void drawDots(int page) {
        dots.setText(page == 0 ? "●  ○" : "○  ●");
    }

    private LinearLayout column() {
        LinearLayout v = new LinearLayout(this);
        v.setOrientation(LinearLayout.VERTICAL);
        // keeps the search field from grabbing focus (and the keyboard) on start
        v.setFocusableInTouchMode(true);
        return v;
    }

    private TextView text(String s, int sp, int color) {
        TextView v = new TextView(this);
        v.setText(s);
        v.setTextSize(sp);
        v.setTextColor(color);
        v.setTypeface(mono);
        return v;
    }

    private TextView row() {
        TextView v = text("", 18, FG);
        v.setSingleLine(true);
        v.setEllipsize(TextUtils.TruncateAt.END);
        v.setGravity(Gravity.CENTER_VERTICAL);
        v.setPadding(dp(24), 0, dp(24), 0);
        v.setMinHeight(dp(48));
        return v;
    }

    private TextClock clock(String h24, String h12, int sp, int color) {
        TextClock v = new TextClock(this);
        v.setFormat24Hour(h24);
        v.setFormat12Hour(h12);
        v.setTextSize(sp);
        v.setTextColor(color);
        v.setTypeface(mono);
        v.setGravity(Gravity.CENTER);
        return v;
    }

    private StateListDrawable pressable() {
        StateListDrawable d = new StateListDrawable();
        GradientDrawable on = new GradientDrawable();
        on.setColor(PRESS);
        d.addState(new int[] {android.R.attr.state_pressed}, on);
        return d;
    }

    private int dp(int v) {
        return Math.round(v * getResources().getDisplayMetrics().density);
    }
}
