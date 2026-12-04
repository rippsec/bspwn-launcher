package dev.intuitile.launcher;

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
        Pins m = new Pins("a\nb\nc");
        m.move("c", -1);
        check(m.save().equals("a\nc\nb\n"), "move up");
        m.move("a", 1);
        check(m.save().equals("c\na\nb\n"), "move down");
        m.move("c", -1);
        m.move("b", 1);
        m.move("zz", 1);
        check(m.save().equals("c\na\nb\n"), "ends and unknown ids stay");
        check(Pins.order("", "a", "b", "c").save().equals("a\nb\nc\n"), "default order");
        check(Pins.order("c\nzz\na", "a", "b", "c").save().equals("c\na\nb\n"), "saved order");
        System.out.println("PinsTest ok");
    }
}
