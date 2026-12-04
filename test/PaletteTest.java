package dev.intuitile.launcher;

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
        for (int c : new int[] {0xffff0000, 0xff00ff00, 0xff0000ff, 0xff336699, 0xffffffff, 0xff000000}) {
            float[] h = Palette.hsv(c);
            check(Palette.rgb(h[0], h[1], h[2]) == c, "hsv round trip " + Palette.hex(c));
        }
        int[] sky = new int[100];
        for (int i = 0; i < sky.length; i++) sky[i] = i < 70 ? 0xffdde8f5 : 0xff2f9e2f;
        for (int[] picture : new int[][] {sky, {0xffffffff}, {0xff000000}, {0xff203080}}) {
            int[] p = Palette.fromPixels(picture);
            check(!Palette.light(p[0]), "dark background");
            check(Palette.ratio(p[1], p[0]) >= 7, "text readable");
            check(Palette.ratio(p[2], p[0]) >= 3.5 && Palette.ratio(p[3], p[0]) >= 3, "rest visible");
        }
        float hue = Palette.hsv(Palette.fromPixels(sky)[3])[0];
        check(hue > 90 && hue < 150, "accent is the vivid green, not the pale sky");
        System.out.println("PaletteTest ok");
    }
}
