package dev.intuitile.launcher;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public class SortTest {
    static Sort.Item item(String label, long installed, int launches) {
        return new Sort.Item() {
            public String label() { return label; }
            public long installed() { return installed; }
            public int launches() { return launches; }
        };
    }

    static void check(Sort sort, String expected) {
        List<Sort.Item> items = new ArrayList<>(Arrays.asList(
                item("b", 3, 0), item("c", 1, 5), item("a", 1, 0)));
        items.sort(sort.order());
        StringBuilder got = new StringBuilder();
        for (Sort.Item i : items) got.append(i.label());
        if (!got.toString().equals(expected)) throw new AssertionError(sort + ": " + got);
    }

    public static void main(String[] args) {
        check(Sort.NAME_AZ, "abc");
        check(Sort.NAME_ZA, "cba");
        check(Sort.DATE, "bac");
        check(Sort.USAGE, "cab");
        System.out.println("SortTest ok");
    }
}
