package dev.intuitile.launcher;

public class PendingTest {
    static void check(boolean ok, String what) { if (!ok) throw new AssertionError(what); }

    public static void main(String[] args) {
        Pending p = new Pending("");
        p.post("a#0", 1, false);
        p.post("a#0", 1, false);
        p.post("a#0", 2, false);
        p.post("a#0", -3, true);
        p.post("b#0", 4, true);
        check(p.counts().get("a#0") == 2 && p.counts().get("b#0") == 1, "count");
        check(new Pending(p.text()).counts().equals(p.counts()), "survives a restart");
        p.read("a#0", 1);
        check(p.counts().get("a#0") == 1, "one read");
        p.read("zz", 9);
        p.open("a#0");
        check(!p.counts().containsKey("a#0") && p.counts().size() == 1, "open reads all");
        p.clear();
        check(p.counts().isEmpty() && p.text().isEmpty(), "clear");
        check(Names.letter("\u00e9clair").equals("E") && Names.letter("zoo").equals("Z"), "letters");
        check(Names.letter("2048").equals("#") && Names.letter("").equals("#"), "others");
        System.out.println("PendingTest ok");
    }
}
