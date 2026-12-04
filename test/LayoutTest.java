package dev.bspwn.launcher;

import java.util.Arrays;

public class LayoutTest {
    static void check(boolean ok, String what) { if (!ok) throw new AssertionError(what); }

    static String order(Layout l) {
        StringBuilder s = new StringBuilder();
        for (Layout.Space x : l.spaces) s.append(x.name).append(' ');
        return s.toString().trim();
    }

    public static void main(String[] args) {
        Layout l = Layout.starting(true, Arrays.asList("clock", "sliders", "media", "pinned"));
        check(order(l).equals("search home apps work") && l.home().equals("home"), "start");
        Layout.Space music = l.add(Layout.BLANK);
        check(music.name.equals("workspace_1") && order(l).equals("search home workspace_1 apps work"), "add");
        l.rename("workspace_1", "music");
        l.put("sliders", "music");
        l.put("media", "music");
        check(l.where("media").name.equals("music") && !l.find("home").widgets.contains("media"), "moved");
        l.shift("media", -1);
        check(l.find("music").widgets.equals(Arrays.asList("media", "sliders")), "widget order");
        Layout again = Layout.parse(l.text());
        check(again.text().equals(l.text()), "round trip");
        l.setHome("music");
        l.rename("music", "tunes");
        check(l.home().equals("tunes"), "home follows a rename");
        l.move("tunes", -1);
        check(order(l).equals("search tunes home apps work"), "reorder");
        check(l.remove("tunes") && l.home().equals("home") && l.where("media") == null, "remove home");
        check(!l.remove("home"), "the last blank space stays");
        check(l.add(Layout.APPS) == null, "one apps space");
        check(l.remove("apps") && l.add(Layout.APPS) != null, "special spaces come back");
        l.put("clock", "apps");
        check(l.where("clock").name.equals("home"), "no widgets on special spaces");
        check(l.refusal("home", "search") != null && l.refusal("home", "") != null, "names");
        Layout broken = Layout.parse("widgets\ta\tclock,clock,zzz\nwidgets\tb\tclock\nhome\tgone");
        check(broken.find("a").widgets.size() == 1 && broken.find("b").widgets.isEmpty(), "duplicates");
        check(broken.home().equals("a"), "missing home");
        check(Layout.parse("").spaces.size() == 1, "empty");
        System.out.println("LayoutTest ok");
    }
}
