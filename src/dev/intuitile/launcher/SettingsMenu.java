package dev.intuitile.launcher;

import android.app.Activity;
import android.app.Dialog;
import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.content.SharedPreferences;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.inputmethod.EditorInfo;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;

/** The settings windows. Every change is saved at once and the home screen rebuilt. */
final class SettingsMenu {
    static final int PICK_WALLPAPER = 2, EXPORT = 3, IMPORT = 4;
    static final String[] MEDIA_ICONS = {"symbols", "ascii", "boxed"};
    /** Parts of widgets that can be hidden. */
    private static final String[][] PARTS = {
            {"clock", "time"}, {"date", "date"}, {"battery", "battery"},
            {"weather", "weather"}, {"lamp", "lamp"}, {"dots", "page dots"},
    };

    private final Main activity;

    SettingsMenu(Main activity) {
        this.activity = activity;
    }

    /** Sections that open one at a time, seven rows on screen. */
    private void up() {
        open(activity.viaHomeMenu ? home() : main());
    }

    Dialog main() {
        activity.viaHomeMenu = false;
        Theme t = activity.theme;
        Tui w = new Tui(activity, t, "Settings").limit(7);
        String open = t.prefs.getString("section", "");
        w.item("search settings >", () -> open(search()));

        if (section(w, open, "look")) {
            w.item("theme .......... " + shown(t.name()), () -> open(themes()));
            w.item("colours ........ >", () -> open(colours()));
            w.item("wallpaper ...... >", () -> open(wallpaper()));
            w.item("font ........... " + Palette.title(t.prefs.getString("font", Theme.FONTS[0])),
                    () -> open(choose("font", "Font", Theme.FONTS)));
            w.item("text style ..... " + Palette.title(t.prefs.getString("backing", Theme.BACKINGS[0])),
                    () -> open(choose("backing", "Text style", Theme.BACKINGS)));
            w.item("lines & frames . >", () -> open(lines()));
        }
        if (section(w, open, "home screen")) {
            w.item("spaces ......... >", () -> open(spaces()));
            w.item("show / hide .... >", () -> open(widgets()));
            w.item("indicator order  >", () -> open(arrange("main")));
            w.item("audio icons .... " + Palette.title(mediaIcons()), () -> {
                nextMediaIcons();
                apply("main");
            });
            boolean full = t.prefs.getBoolean("fullscreen", false);
            w.item("fullscreen ..... " + (full ? "On" : "Off"), () -> {
                t.prefs.edit().putBoolean("fullscreen", !full).apply();
                apply("main");
            });
            boolean tap = t.prefs.getBoolean("doubleTap", true);
            w.item("double tap lock  " + (tap ? "On" : "Off"), () -> {
                t.prefs.edit().putBoolean("doubleTap", !tap).apply();
                apply("main");
            });
            if (!full) {
                boolean line = t.prefs.getBoolean("statusLine", false);
                w.item("status line .... " + (line ? "Below" : "Off"), () -> {
                    t.prefs.edit().putBoolean("statusLine", !line).apply();
                    apply("main");
                });
            }
            if (t.on("weather")) w.item("weather place .. >", activity::askPlace);
        }
        if (section(w, open, "apps")) {
            boolean keyboard = t.prefs.getBoolean("drawerKeyboard", true);
            w.item("auto keyboard .. " + (keyboard ? "On" : "Off"), () -> {
                t.prefs.edit().putBoolean("drawerKeyboard", !keyboard).apply();
                apply("main");
            });
            boolean tiled = t.prefs.getString("drawer", "full").equals("tiled");
            w.item("app list ....... " + (tiled ? "Tiled" : "Full"), () -> {
                t.prefs.edit().putString("drawer", tiled ? "full" : "tiled").apply();
                apply("main");
            });
            String appIcons = t.prefs.getString("icons", AppIcons.STYLES[0]);
            w.item("app icons ...... " + Palette.title(appIcons), () -> open(appIcons()));
            String marks = t.prefs.getString("marks", Marks.STYLES[0]);
            w.item("notif marks .... " + Palette.title(marks), () -> open(marks()));
            if (!MediaBar.allowed(activity)) {
                w.item("grant notification access >", () -> activity.startActivity(
                        new Intent(android.provider.Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)));
            }
        }
        if (section(w, open, "search")) {
            w.item("search with .... >", () -> open(webSearch()));
        }
        if (section(w, open, "backup")) {
            w.item("export settings >", () -> file(Intent.ACTION_CREATE_DOCUMENT, EXPORT));
            w.item("import settings >", () -> file(Intent.ACTION_OPEN_DOCUMENT, IMPORT));
        }
        // to the long press menu on blank spaces; elsewhere there is nothing before
        w.item("[ back ]", () -> {
            if (activity.onBlankSpace()) open(home());
        });
        return w.show();
    }

    private void file(String action, int request) {
        Intent i = new Intent(action).addCategory(Intent.CATEGORY_OPENABLE);
        i.setType(request == EXPORT ? "text/plain" : "*/*");
        if (request == EXPORT) i.putExtra(Intent.EXTRA_TITLE, "intuitile-backup.txt");
        try {
            activity.startActivityForResult(i, request);
        } catch (ActivityNotFoundException e) {
            toast("No file window on this phone");
        }
    }

    /** Shows what a file would change before anything is touched. */
    void confirmImport(Backup backup) {
        if (backup == null) {
            toast("That is not a launcher backup file");
            return;
        }
        int settings = 0, renames = 0;
        boolean picture = false, layout = false;
        for (Backup.Entry e : backup.entries) {
            if (e.file.equals("names")) renames++;
            else if (e.file.equals("wallpaper")) picture = true;
            else settings++;
            layout |= e.key.equals("layout");
        }
        Tui w = new Tui(activity, activity.theme, "Import settings?");
        w.note("This replaces your current settings:\n" + settings + " settings, " + renames
                + " renamed apps,\n" + (layout ? "a layout of spaces" : "no layout") + ", "
                + (picture ? "a wallpaper" : "no wallpaper")
                + (backup.rejected > 0 ? "\n" + backup.rejected + " lines were refused" : ""));
        w.item("yes, replace them", () -> {
            try {
                Transfer.apply(activity, backup);
                apply("main");
            } catch (java.io.IOException | IllegalArgumentException e) {
                toast("Import failed: " + e.getMessage());
            }
        });
        w.item("< back", () -> open(main()));
        open(w.show());
    }

    /** A setting that can be found by name: where it lives and what choosing it does. */
    private static final class Entry {
        final String name, words;
        final Runnable go;
        Entry(String name, String words, Runnable go) {
            this.name = name;
            this.words = name + " " + words;
            this.go = go;
        }
    }

    private List<Entry> entries() {
        List<Entry> e = new ArrayList<>();
        e.add(new Entry("theme", "look colour scheme dark light", () -> open(themes())));
        e.add(new Entry("colours", "look wheel hex custom save", () -> open(colours())));
        e.add(new Entry("wallpaper", "look picture background shade solid pywal", () -> open(wallpaper())));
        e.add(new Entry("font", "look text typeface", () -> open(choose("font", "Font", Theme.FONTS))));
        e.add(new Entry("text style", "look box fill frame shadow glow readability",
                () -> open(choose("backing", "Text style", Theme.BACKINGS))));
        e.add(new Entry("lines & frames", "look border divider widgets pinned", () -> open(lines())));
        e.add(new Entry("spaces", "home screen workspace page add remove order rename", () -> open(spaces())));
        e.add(new Entry("show / hide", "home screen clock date battery weather lamp page dots", () -> open(widgets())));
        e.add(new Entry("indicator order", "home screen battery weather lamp arrange", () -> open(arrange("main"))));
        e.add(new Entry("focus mode", "privacy hide apps notifications", this::focus));
        e.add(new Entry("clock", "seconds next alarm time date widget", () -> open(widgetSettings("clock"))));
        e.add(new Entry("audio icons", "home screen media music buttons", () -> section("home screen")));
        e.add(new Entry("fullscreen", "home screen status bar line tray", () -> section("home screen")));
        e.add(new Entry("status line", "home screen bar tray below fullscreen", () -> section("home screen")));
        e.add(new Entry("double tap lock", "home screen turn off", () -> section("home screen")));
        if (activity.theme.on("weather")) {
            e.add(new Entry("weather place", "city location", activity::askPlace));
        }
        e.add(new Entry("auto keyboard", "apps drawer search typing", () -> section("apps")));
        e.add(new Entry("app list", "apps drawer tiled window fullscreen", () -> section("apps")));
        e.add(new Entry("app icons", "apps original mono symbols", () -> open(appIcons())));
        e.add(new Entry("notification marks", "apps badge counter asterisk", () -> open(marks())));
        e.add(new Entry("search with", "web engine google duckduckgo assistant ai", () -> open(webSearch())));
        e.add(new Entry("export settings", "backup save file", () -> file(Intent.ACTION_CREATE_DOCUMENT, EXPORT)));
        e.add(new Entry("import settings", "backup restore file", () -> file(Intent.ACTION_OPEN_DOCUMENT, IMPORT)));
        return e;
    }

    /** Shows the main window with one section open, for settings that are switched there. */
    private void section(String name) {
        activity.theme.prefs.edit().putString("section", name).apply();
        open(main());
    }

    private Dialog search() {
        Tui w = new Tui(activity, activity.theme, "Search settings").limit(7);
        List<Entry> all = entries();
        List<String> words = new ArrayList<>();
        for (Entry e : all) words.add(e.words);
        EditText field = new EditText(activity);
        field.setTypeface(activity.theme.mono);
        field.setTextSize(16);
        field.setTextColor(activity.theme.fg);
        field.setHintTextColor(activity.theme.dim);
        field.setHint(activity.theme.searchHint("what to change"));
        field.setSingleLine(true);
        field.setImeOptions(EditorInfo.IME_ACTION_GO | EditorInfo.IME_FLAG_NO_EXTRACT_UI);
        LinearLayout found = new LinearLayout(activity);
        found.setOrientation(LinearLayout.VERTICAL);
        Dialog[] shown = new Dialog[1];
        Runnable list = () -> {
            found.removeAllViews();
            for (int i : Find.matches(words, field.getText().toString())) {
                Entry e = all.get(i);
                TextView row = new TextView(activity);
                row.setText(Palette.title(e.name));
                row.setTypeface(activity.theme.mono);
                row.setTextSize(16);
                row.setTextColor(activity.theme.fg);
                row.setGravity(Gravity.CENTER_VERTICAL);
                row.setPadding(activity.theme.dp(12), 0, activity.theme.dp(12), 0);
                row.setBackground(activity.theme.pressable());
                row.setOnClickListener(v -> {
                    shown[0].dismiss();
                    e.go.run();
                });
                found.addView(row, new LinearLayout.LayoutParams(-1, activity.theme.dp(46)));
            }
            if (found.getChildCount() == 0) {
                TextView none = new TextView(activity);
                none.setText("  nothing found");
                none.setTypeface(activity.theme.mono);
                none.setTextColor(activity.theme.dim);
                found.addView(none);
            }
        };
        field.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int a, int b, int c) {}
            @Override public void onTextChanged(CharSequence s, int a, int b, int c) {}
            @Override public void afterTextChanged(Editable s) { list.run(); }
        });
        field.setOnEditorActionListener((v, action, event) -> {
            List<Integer> first = Find.matches(words, field.getText().toString());
            if (!first.isEmpty()) {
                shown[0].dismiss();
                all.get(first.get(0)).go.run();
            }
            return true;
        });
        list.run();
        w.view(field);
        w.view(found);
        w.item("< back", () -> open(main()));
        shown[0] = w.show();
        return shown[0];
    }

    /** Adds a section heading and says whether its rows should follow. */
    private boolean section(Tui w, String open, String name) {
        boolean is = open.equals(name);
        w.item((is ? "\u25be " : "\u25b8 ") + Palette.title(name), () -> {
            activity.theme.prefs.edit().putString("section", is ? "" : name).apply();
            open(main());
        });
        if (is) w.revealLast();
        return is;
    }

    /** What a long press on the home screen offers. */
    Dialog home() {
        String here = activity.currentSpace();
        activity.viaHomeMenu = true;
        Tui w = new Tui(activity, activity.theme, here);
        w.item("focus mode", this::focus);
        w.item("widgets here >", () -> open(widgetsOf(here)));
        w.item("new space >", () -> open(newSpace()));
        w.item("spaces >", () -> open(spaces()));
        w.item("remove this space >", () -> open(confirmRemove(here)));
        w.item("wallpaper >", () -> open(wallpaper()));
        w.item("lines & frames >", () -> open(lines()));
        w.item("all settings >", () -> open(main()));
        w.item("font >", () -> open(choose("font", "Font", Theme.FONTS)));
        w.item("[ back ]", () -> {});
        return w.show();
    }

    /** Hides apps and notifications until "exit focus" is tapped. */
    private void focus() {
        activity.theme.prefs.edit().putBoolean("focus", true).apply();
        apply(null);
    }

    private Layout layout() {
        return Main.layout(activity.theme);
    }

    /** Saves the spaces, rebuilds, and reopens a window while showing "space". */
    private void save(Layout layout, String reopen, String space) {
        activity.theme.prefs.edit().putString("layout", layout.text()).apply();
        activity.rebuild(reopen, space);
    }

    private Dialog spaces() {
        Layout l = layout();
        Tui w = new Tui(activity, activity.theme, "Spaces");
        w.note("Left to right. Tap one to change it.");
        for (int i = 0; i < l.spaces.size(); i++) {
            String name = l.spaces.get(i).name;
            w.exact((i + 1) + ". " + name + (name.equals(l.home()) ? "  (home)" : ""),
                    () -> open(space(name)));
        }
        if (l.spaces.size() > 1) w.item("reorder >", () -> open(arrangeSpaces()));
        w.item("[+] new space >", () -> open(newSpace()));
        w.item("< back", this::up);
        return w.show();
    }

    private Dialog arrangeSpaces() {
        boolean[] changed = {false};
        Tui w = new Tui(activity, activity.theme, "Order of spaces").limit(8);
        w.note("Top is the leftmost.");
        w.arrange(new Tui.Order() {
            @Override public List<String> keys() {
                List<String> names = new ArrayList<>();
                for (Layout.Space s : layout().spaces) names.add(s.name);
                return names;
            }
            @Override public String name(String key) { return key; }
            @Override public void move(String key, int by) {
                Layout l = layout();
                l.move(key, by);
                activity.theme.prefs.edit().putString("layout", l.text()).apply();
                changed[0] = true;
            }
        });
        return lasting(w, changed, "spaces", activity.currentSpace());
    }

    private Dialog newSpace() {
        Layout l = layout();
        Tui w = new Tui(activity, activity.theme, "New space");
        w.item("[+] blank, for widgets", () -> {
            Layout.Space made = l.add(Layout.BLANK);
            save(l, "widgets:" + made.name, made.name);
        });
        for (String kind : new String[] {Layout.SEARCH, Layout.APPS, Layout.WORK}) {
            if (!l.has(kind)) {
                w.item("[+] " + kind, () -> {
                    Layout.Space made = l.add(kind);
                    save(l, "spaces", made.name);
                });
            }
        }
        w.item("< back", () -> open(spaces()));
        return w.show();
    }

    private Dialog space(String name) {
        Layout l = layout();
        Layout.Space s = l.find(name);
        if (s == null) return spaces();
        Tui w = new Tui(activity, activity.theme, name);
        if (s.kind.equals(Layout.BLANK)) w.item("widgets >", () -> open(widgetsOf(name)));
        w.item("rename >", () -> open(rename(name)));
        if (!name.equals(l.home())) {
            w.item("[*] set as home", () -> {
                l.setHome(name);
                save(l, "spaces", name);
            });
        }
        w.item("[x] delete", () -> open(confirmRemove(name)));
        w.item("< back", () -> open(spaces()));
        return w.show();
    }

    private Dialog confirmRemove(String name) {
        Tui w = new Tui(activity, activity.theme, "Remove " + name + "?");
        w.note("Its widgets can be added again elsewhere.");
        w.item("yes, remove it", () -> {
            Layout l = layout();
            if (l.remove(name)) save(l, null, l.home());
            else toast("Keep at least one blank space");
        });
        w.item("no", () -> {});
        return w.show();
    }

    private Dialog rename(String old) {
        Tui w = new Tui(activity, activity.theme, "Rename " + old);
        w.input(old, "name", name -> {
            Layout l = layout();
            String refusal = l.refusal(old, name);
            if (refusal != null) {
                toast(refusal);
                open(rename(old));
                return;
            }
            l.rename(old, name);
            save(l, "space:" + name, name);
        });
        w.item("< back", () -> open(space(old)));
        return w.show();
    }

    /** Ticking a widget that sits in another space moves it here. */
    private Dialog widgetsOf(String name) {
        Layout l = layout();
        Layout.Space s = l.find(name);
        if (s == null || !s.kind.equals(Layout.BLANK)) return spaces();
        Tui w = new Tui(activity, activity.theme, name + ": widgets");
        for (String widget : Layout.WIDGETS) {
            Layout.Space where = l.where(widget);
            boolean here = where == s;
            String elsewhere = where == null || here ? "" : "  (" + where.name + ")";
            w.exact((here ? "[x] " : "[ ] ") + widget + elsewhere, () -> {
                if (here) l.take(widget);
                else l.put(widget, name);
                save(l, "widgets:" + name, name);
            });
        }
        for (String widget : s.widgets) {
            if (Arrays.asList(Layout.WIDGETS).contains(widget)) continue;
            w.exact("[x] " + activity.widgets().label(widget) + " >", () -> open(other(name, widget)));
        }
        w.item("[+] android widget >", () -> activity.widgets().choose(name));
        w.item("[+] gap", () -> {
            Layout now = layout();
            now.put(now.newGap(), name);
            save(now, "widgets:" + name, name);
        });
        if (s.widgets.size() > 1) w.item("order >", () -> open(order(name)));
        w.item("< back", () -> open(activity.viaHomeMenu && name.equals(activity.currentSpace())
                ? home() : space(name)));
        return w.show();
    }

    /** Another app's widget: its height, or remove it. */
    private Dialog other(String space, String widget) {
        boolean[] changed = {false};
        Tui w = new Tui(activity, activity.theme, activity.widgets().label(widget));
        if (widget.startsWith("android:")) {
            int id = Integer.parseInt(widget.substring(8));
            for (int by : new int[] {40, -40}) {
                w.again(by > 0 ? "[+] taller" : "[-] shorter", () -> {
                    activity.widgets().resize(id, by);
                    changed[0] = true;
                });
            }
        }
        w.item("[x] remove", () -> {
            changed[0] = false; // saved and rebuilt right here
            Layout l = layout();
            l.take(widget);
            save(l, "widgets:" + space, space);
        });
        return lasting(w, changed, "widgets:" + space, space);
    }

    private Dialog order(String name) {
        boolean[] changed = {false};
        Tui w = new Tui(activity, activity.theme, name + ": order").limit(8);
        w.arrange(new Tui.Order() {
            @Override public List<String> keys() {
                return new ArrayList<>(layout().find(name).widgets);
            }
            @Override public String name(String key) { return activity.widgets().label(key); }
            @Override public void move(String key, int by) {
                Layout l = layout();
                l.shift(key, by);
                activity.theme.prefs.edit().putString("layout", l.text()).apply();
                changed[0] = true;
            }
        });
        return lasting(w, changed, "widgets:" + name, name);
    }

    /**
     * Shows a window whose changes are saved as they happen. The screen is rebuilt
     * once, when it closes; "< back" then returns to the window named "back".
     */
    private Dialog lasting(Tui w, boolean[] changed, String back, String space) {
        boolean[] done = {false};
        w.item("< back", () -> done[0] = true);
        Dialog d = w.show();
        d.setOnDismissListener(x -> {
            if (activity.isDestroyed()) return;
            // after the row's own command, which runs right after dismissing
            activity.getWindow().getDecorView().post(() -> {
                if (changed[0]) activity.rebuild(done[0] ? back : null, space);
                else if (done[0] && back != null) show(back);
            });
        });
        return d;
    }

    private Dialog lines() {
        Tui w = new Tui(activity, activity.theme, "Lines & frames");
        toggle(w, "widgetFrames", "frames around widgets", false, "lines");
        toggle(w, "pinnedFrame", "frame around pinned apps", true, "lines");
        toggle(w, "pinnedLines", "lines between pinned apps", true, "lines");
        toggle(w, "listLines", "lines in the app list", false, "lines");
        w.item("colour ......... " + Palette.hex(activity.theme.line), () -> open(pick(3, "lines")));
        w.item("< back", this::up);
        return w.show();
    }

    private Dialog webSearch() {
        Tui w = new Tui(activity, activity.theme, "Search with").limit(8);
        String current = activity.theme.prefs.getString("engine", Web.ENGINES[0]);
        for (Map.Entry<String, String> target : Targets.all(activity).entrySet()) {
            w.exact((target.getKey().equals(current) ? "(*) " : "( ) ") + target.getValue(), () -> {
                activity.theme.prefs.edit().putString("engine", target.getKey()).apply();
                apply("web");
            });
        }
        w.item("< back", this::up);
        return w.show();
    }

    private void toggle(Tui w, String key, String name, boolean unset, String reopen) {
        boolean on = activity.theme.prefs.getBoolean(key, unset);
        w.item((on ? "[x] " : "[ ] ") + name, () -> {
            activity.theme.prefs.edit().putBoolean(key, !on).apply();
            apply(reopen);
        });
    }

    /** Whether the hold panel of this widget offers settings of its own. */
    static boolean hasSettings(String name) {
        return name.equals("clock") || name.equals("status") || name.equals("media")
                || name.equals("pinned");
    }

    /** The settings that belong to one widget, reached by holding it. */
    private Dialog widgetSettings(String name) {
        String here = "widget:" + name;
        Tui w = new Tui(activity, activity.theme, Palette.title(name));
        switch (name) {
            case "clock":
                toggle(w, "clock", "time", true, here);
                toggle(w, "clockSeconds", "seconds", false, here);
                toggle(w, "date", "date", true, here);
                toggle(w, "nextAlarm", "next alarm", false, here);
                break;
            case "status":
                toggle(w, "battery", "battery", true, here);
                toggle(w, "weather", "weather", true, here);
                toggle(w, "lamp", "lamp", true, here);
                w.item("indicator order >", () -> open(arrange(here)));
                if (activity.theme.on("weather")) w.item("weather place >", activity::askPlace);
                break;
            case "media":
                w.item("audio icons .... " + Palette.title(mediaIcons()), () -> {
                    nextMediaIcons();
                    apply(here);
                });
                break;
            default:
                int rows = activity.theme.prefs.getInt("pinnedRows", 6);
                w.item("rows shown ..... " + rows, () -> {
                    activity.theme.prefs.edit().putInt("pinnedRows", rows >= 10 ? 3 : rows + 1).apply();
                    apply(here);
                });
                toggle(w, "pinnedFrame", "frame", true, here);
                toggle(w, "pinnedLines", "lines between apps", true, here);
        }
        w.item("< back", () -> activity.widgetPanel(name));
        return w.show();
    }

    private String mediaIcons() {
        return activity.theme.prefs.getString("mediaIcons", MEDIA_ICONS[0]);
    }

    private void nextMediaIcons() {
        int at = Arrays.asList(MEDIA_ICONS).indexOf(mediaIcons());
        activity.theme.prefs.edit()
                .putString("mediaIcons", MEDIA_ICONS[(at + 1) % MEDIA_ICONS.length]).apply();
    }

    private Dialog arrange(String back) {
        boolean[] changed = {false};
        Tui w = new Tui(activity, activity.theme, "Indicator order");
        w.note("Top is the leftmost.");
        w.arrange(new Tui.Order() {
            @Override public List<String> keys() { return new ArrayList<>(indicators().ids()); }
            @Override public String name(String key) {
                return key + (activity.theme.on(key) ? "" : " (off)");
            }
            @Override public void move(String key, int by) {
                Pins order = indicators();
                order.move(key, by);
                activity.theme.prefs.edit().putString("order", order.save()).apply();
                changed[0] = true;
            }
        });
        return lasting(w, changed, back, activity.currentSpace());
    }

    private Pins indicators() {
        return Pins.order(activity.theme.prefs.getString("order", ""), StatusRow.INDICATORS);
    }


    private Dialog appIcons() {
        Tui w = new Tui(activity, activity.theme, "App icons");
        String current = activity.theme.prefs.getString("icons", AppIcons.STYLES[0]);
        for (String style : AppIcons.STYLES) {
            w.item((style.equals(current) ? "(*) " : "( ) ") + style, () -> {
                activity.theme.prefs.edit().putString("icons", style).apply();
                apply("icons");
            });
        }
        w.item("< back", this::up);
        return w.show();
    }

    /** One of a few named options, saved under "key". */
    private Dialog choose(String key, String title, String[] options) {
        Tui w = new Tui(activity, activity.theme, title);
        String current = activity.theme.prefs.getString(key, options[0]);
        for (String option : options) {
            w.item((option.equals(current) ? "(*) " : "( ) ") + option, () -> {
                activity.theme.prefs.edit().putString(key, option).apply();
                apply(key);
            });
        }
        if (key.equals("backing")) w.note("Helps on busy or light wallpapers.");
        w.item("< back", this::up);
        return w.show();
    }

    private Dialog marks() {
        Tui w = new Tui(activity, activity.theme, "Notification marks");
        String current = activity.theme.prefs.getString("marks", Marks.STYLES[0]);
        for (String style : Marks.STYLES) {
            String sample = style.equals("off") ? "Off"
                    : Marks.before(style, 20) + "Messages" + Marks.after(style, 20);
            w.item((style.equals(current) ? "(*) " : "( ) ") + sample, () -> {
                activity.theme.prefs.edit().putString("marks", style).apply();
                apply("marks");
            });
        }
        w.note("Marks stay until the app is opened.");
        w.item("< back", this::up);
        return w.show();
    }

    /** Built-in names are capitalised; the user's own are shown as typed. */
    private String shown(String theme) {
        return saved().names().contains(theme) ? theme : Palette.title(theme);
    }

    private Saved saved() {
        return new Saved(activity.theme.prefs.getString("saved", ""));
    }

    private Dialog themes() {
        Tui w = new Tui(activity, activity.theme, "Theme");
        Saved own = saved();
        List<String> names = new ArrayList<>(own.names());
        names.addAll(Arrays.asList(Palette.NAMES));
        for (String name : names) {
            boolean current = name.equals(activity.theme.name());
            w.exact((current ? "(*) " : "( ) ") + shown(name), () -> {
                // switching drops unsaved colours, so ask first
                if (activity.theme.modified()) open(keep(name));
                else use(name);
            });
        }
        if (!own.names().isEmpty()) w.item("delete a saved theme >", () -> open(delete()));
        w.item("< back", this::up);
        return w.show();
    }

    private void use(String name) {
        SharedPreferences.Editor edit = activity.theme.prefs.edit().putString("theme", name);
        for (int i = 0; i < Palette.ROLES.length; i++) edit.remove("colour" + i);
        edit.apply();
        apply("themes");
    }

    private Dialog keep(String next) {
        Tui w = new Tui(activity, activity.theme, "Save your colours?");
        w.note("You changed colours and have not saved them.");
        w.item("save them first >", () -> open(saveAs(saved().nextName(), next)));
        w.item("discard and switch", () -> use(next));
        w.item("< back", () -> open(themes()));
        return w.show();
    }

    /** Saves the colours on screen; then switches to "next", or stays on the new theme. */
    private Dialog saveAs(String suggestion, String next) {
        Tui w = new Tui(activity, activity.theme, "Save theme");
        w.input(suggestion, "name", name -> {
            Saved own = saved();
            String refusal = own.refusal(name);
            if (refusal != null) {
                toast(refusal);
                open(saveAs(name, next));
                return;
            }
            int[] colours = new int[Palette.ROLES.length];
            for (int i = 0; i < colours.length; i++) colours[i] = activity.theme.colour(i);
            own.put(name, colours);
            activity.theme.prefs.edit().putString("saved", own.text()).apply();
            toast("Saved as " + name);
            use(next == null ? name : next);
        });
        w.item("< back", () -> open(next == null ? colours() : themes()));
        return w.show();
    }

    private Dialog delete() {
        Tui w = new Tui(activity, activity.theme, "Delete a saved theme");
        for (String name : saved().names()) {
            w.exact("[x] " + name, () -> open(confirmDelete(name)));
        }
        w.item("< back", () -> open(themes()));
        return w.show();
    }

    private Dialog confirmDelete(String name) {
        Tui w = new Tui(activity, activity.theme, "Delete " + name + "?");
        w.item("yes, delete it", () -> {
            Saved own = saved();
            boolean current = name.equals(activity.theme.name());
            // keep what is on screen: it stays as unsaved colours over the default theme
            SharedPreferences.Editor edit = activity.theme.prefs.edit();
            if (current) {
                edit.putString("theme", Palette.NAMES[0]);
                for (int i = 0; i < Palette.ROLES.length; i++) {
                    edit.putInt("colour" + i, activity.theme.colour(i));
                }
            }
            own.remove(name);
            edit.putString("saved", own.text()).apply();
            apply("themes");
        });
        w.item("< back", () -> open(delete()));
        return w.show();
    }

    private Dialog colours() {
        Tui w = new Tui(activity, activity.theme, "Colours");
        for (int i = 0; i < Palette.ROLES.length; i++) {
            int role = i;
            String value = Palette.hex(activity.theme.colour(role));
            w.item(Palette.ROLES[role] + ": " + value, () -> open(pick(role, "colours")));
        }
        if (activity.theme.modified()) {
            w.item("save as theme >", () -> open(saveAs(saved().nextName(), null)));
        } else {
            w.note("Change a colour to save your own theme.");
        }
        w.item("< back", this::up);
        return w.show();
    }

    private Dialog pick(int role, String back) {
        Tui w = new Tui(activity, activity.theme, Palette.title(Palette.ROLES[role]));
        Picker picker = new Picker(activity, activity.theme, role);
        w.view(picker);
        w.item("[ use this colour ]", () -> {
            activity.theme.prefs.edit().putInt("colour" + role, picker.colour()).apply();
            apply(back);
        });
        w.item("type a hex code >", () -> open(colour(role, Palette.hex(picker.colour()), back)));
        w.item("< back", () -> show(back));
        return w.show();
    }

    private Dialog colour(int role, String value, String back) {
        Tui w = new Tui(activity, activity.theme, Palette.title(Palette.ROLES[role]));
        w.input(value, "#rrggbb", text -> {
            Integer colour = Palette.parse(text);
            if (colour == null) {
                toast("Not a colour: use six hex digits, like #1d2024");
                open(colour(role, text, back));
                return;
            }
            activity.theme.prefs.edit().putInt("colour" + role, colour).apply();
            apply(back);
        });
        w.item("< back", () -> show(back));
        return w.show();
    }

    private Dialog wallpaper() {
        Tui w = new Tui(activity, activity.theme, "Wallpaper");
        w.item("choose a picture...", () -> {
            Intent pick = new Intent(Intent.ACTION_OPEN_DOCUMENT)
                    .addCategory(Intent.CATEGORY_OPENABLE).setType("image/*");
            try {
                activity.startActivityForResult(pick, PICK_WALLPAPER);
            } catch (ActivityNotFoundException e) {
                toast("No file picker on this phone");
            }
        });
        w.item("solid colour >", () -> open(solid()));
        if (Wallpaper.file(activity).exists()) {
            w.item("colours from the picture", () -> {
                if (activity.theme.modified()) open(replaceColours());
                else fromPicture();
            });
            shade(w);
            w.item("remove picture", () -> {
                if (!Wallpaper.file(activity).delete()) toast("Could not remove the picture");
                apply("wallpaper");
            });
        } else if (activity.theme.prefs.contains("wallColour")) {
            w.item("use the theme background", () -> {
                activity.theme.prefs.edit().remove("wallColour").apply();
                apply("wallpaper");
            });
        }
        w.item("< back", this::up);
        return w.show();
    }

    private void fromPicture() {
        int[] colours = Wallpaper.colours(activity);
        if (colours == null) {
            toast("Could not read the picture");
            return;
        }
        SharedPreferences.Editor edit = activity.theme.prefs.edit();
        for (int i = 0; i < colours.length; i++) edit.putInt("colour" + i, colours[i]);
        edit.apply();
        toast("Keep them with Colours > Save as theme");
        apply("wallpaper");
    }

    private Dialog replaceColours() {
        Tui w = new Tui(activity, activity.theme, "Replace your colours?");
        w.note("You have changed colours that are not saved.");
        w.item("save them first >", () -> open(saveAs(saved().nextName(), null)));
        w.item("replace them", this::fromPicture);
        w.item("< back", () -> open(wallpaper()));
        return w.show();
    }

    /** How strongly the picture is covered by the background colour: 0 to 90%. */
    private void shade(Tui w) {
        Theme t = activity.theme;
        TextView label = new TextView(activity);
        label.setTypeface(t.mono);
        label.setTextSize(16);
        label.setTextColor(t.fg);
        label.setPadding(t.dp(12), t.dp(8), t.dp(12), 0);
        int[] ends = t.barColours();
        SeekBar bar = new SeekBar(activity, ends[0], ends[1]);
        bar.live = true;
        int now = t.prefs.getInt("shade", 40);
        label.setText("Shade " + now + "%");
        bar.show(now / 90f);
        bar.listener = fraction -> {
            int value = Math.round(fraction * 90);
            if (value == t.prefs.getInt("shade", 40)) return;
            t.prefs.edit().putInt("shade", value).apply();
            label.setText("Shade " + value + "%");
            activity.paintWindow(); // preview behind the window
        };
        w.view(label);
        LinearLayout pad = new LinearLayout(activity);
        pad.setPadding(t.dp(16), 0, t.dp(16), 0);
        pad.addView(bar, new LinearLayout.LayoutParams(-1, t.dp(44)));
        w.view(pad);
    }

    private Dialog solid() {
        Tui w = new Tui(activity, activity.theme, "Solid colour");
        Picker picker = new Picker(activity, activity.theme, 0, Wallpaper.solid(activity.theme));
        w.view(picker);
        w.item("[ use this colour ]", () -> {
            if (Wallpaper.file(activity).exists() && !Wallpaper.file(activity).delete()) {
                toast("Could not remove the picture");
            }
            activity.theme.prefs.edit().putInt("wallColour", picker.colour()).apply();
            apply("wallpaper");
        });
        w.item("< back", () -> open(wallpaper()));
        return w.show();
    }

    private Dialog widgets() {
        Tui w = new Tui(activity, activity.theme, "Show / hide");
        for (String[] widget : PARTS) {
            boolean on = activity.theme.on(widget[0]);
            w.item((on ? "[x] " : "[ ] ") + widget[1], () -> {
                activity.theme.prefs.edit().putBoolean(widget[0], !on).apply();
                apply("widgets");
            });
        }
        w.item("< back", this::up);
        return w.show();
    }

    /** Opens the named window; used again after the screen is rebuilt. */
    void show(String name) {
        // "window" or "window:space"
        String[] part = name.split(":", 2);
        String space = part.length > 1 ? part[1] : "";
        switch (part[0]) {
            case "spaces": open(spaces()); break;
            case "space": open(space(space)); break;
            case "widgets": open(space.isEmpty() ? widgets() : widgetsOf(space)); break;
            case "order": open(order(space)); break;
            case "themes": open(themes()); break;
            case "marks": open(marks()); break;
            case "lines": open(lines()); break;
            case "web": open(webSearch()); break;
            case "home": open(home()); break;
            case "font": open(choose("font", "Font", Theme.FONTS)); break;
            case "backing": open(choose("backing", "Text style", Theme.BACKINGS)); break;
            case "icons": open(appIcons()); break;
            case "arrange": open(arrange("main")); break;
            case "widget": open(widgetSettings(space)); break;
            case "colours": open(colours()); break;
            case "wallpaper": open(wallpaper()); break;
            default: open(main());
        }
    }

    private void open(Dialog d) {
        activity.track(d);
    }

    private void apply(String reopen) {
        activity.rebuild(reopen, activity.currentSpace());
    }

    private void toast(String message) {
        Toast.makeText(activity, message, Toast.LENGTH_LONG).show();
    }
}
