package dev.bspwn.launcher;

public class PaletteTest {
    static void check(boolean ok, String what) { if (!ok) throw new AssertionError(what); }

    public static void main(String[] args) {
        check(Palette.parse("#0000a8") == 0xff0000a8, "hash");
        check(Palette.parse(" FFFFFF ") == 0xffffffff, "no hash");
        check(Palette.parse("#fff") == null && Palette.parse("blue") == null, "invalid");
        check(Palette.hex(0xff0000a8).equals("#0000a8"), "hex");
        check(Palette.light(0xffeeeae0) && !Palette.light(0xff111214), "light");
        check(Palette.preset("nope")[0] == Palette.preset("bspwn")[0], "fallback");
        for (String n : Palette.NAMES) check(Palette.preset(n).length == Palette.ROLES.length, n);
        check(Palette.contrast(0xff406080, 1f) == 0xff406080, "contrast identity");
        check(Palette.contrast(0xff406080, 0f) == 0xff808080, "contrast flat");
        check(Palette.contrast(0xff10f080, 2f) == 0xff00ff80, "contrast clamps");
        check(Math.abs(Palette.ratio(0xff000000, 0xffffffff) - 21) < 0.01, "ratio");
        System.out.println("PaletteTest ok");
    }
}
