package dev.intuitile.launcher;

public class SymbolsTest {
    static void check(int got, int want) {
        if (got != want) throw new AssertionError(Integer.toHexString(got));
    }

    public static void main(String[] args) {
        check(Symbols.pick("org.mozilla.firefox", "Firefox", -1), 0xF0239);
        check(Symbols.pick("x.y", "Camera", -1), 0xF0100);
        check(Symbols.pick("x.y", "Zzz", 0), 0xF0296);
        check(Symbols.pick("x.y", "Zzz", -1), 0xF08C6);
        check(Symbols.pick("x.y", "Zzz", 99), 0xF08C6);
        System.out.println("SymbolsTest ok");
    }
}
