package dev.bspwn.launcher;

public class PinsTest {
    static void check(boolean ok, String what) { if (!ok) throw new AssertionError(what); }

    public static void main(String[] args) {
        Pins p = new Pins("");
        check(p.ids().isEmpty(), "empty");
        for (int i = 0; i < Pins.MAX; i++) check(p.add("a" + i), "add " + i);
        check(!p.add("extra"), "full");
        check(p.add("a0") && p.ids().size() == Pins.MAX, "no duplicate");
        check(new Pins(p.save()).ids().equals(p.ids()), "round trip keeps order");
        p.remove("a2");
        check(!p.has("a2") && p.add("extra"), "remove frees a slot");
        System.out.println("PinsTest ok");
    }
}
