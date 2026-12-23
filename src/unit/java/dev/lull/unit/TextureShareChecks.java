package dev.lull.unit;

import dev.lull.optsupport.SharedPictures;
import java.util.Arrays;
import java.util.concurrent.atomic.AtomicInteger;

/** SharedPictures: equal pictures held once, every user owns what it takes. */
public final class TextureShareChecks {
    private TextureShareChecks() {}

    public static void run() {
        AtomicInteger closed = new AtomicInteger();
        SharedPictures<int[]> held = new SharedPictures<>(Arrays::equals, int[]::clone, p -> closed.incrementAndGet());
        int[] first = {1, 2};
        SharedPictures.Holder<int[]> a = held.add(first, 7);
        SharedPictures.Holder<int[]> b = held.add(new int[] {1, 2}, 7);
        SharedPictures.Holder<int[]> other = held.add(new int[] {3}, 7);   // same hash, other content
        check(a == b && a != other && closed.get() == 1, "equal pictures share one holder, the second is closed");

        int[] one = held.take(a);
        check(one != first && Arrays.equals(one, first), "an earlier user gets a copy");
        one[0] = 9;
        check(held.take(b) == first && first[0] == 1, "the last user gets the held picture, unchanged by the other's write");

        held.drop(other);
        check(closed.get() == 2, "the last user's drop closes the picture");

        SharedPictures.Holder<int[]> c = held.add(new int[] {4}, 1);
        held.add(new int[] {4}, 1);
        held.drop(c);
        check(closed.get() == 3, "a drop with another user left closes nothing but the duplicate");
        check(held.take(c)[0] == 4 && held.add(new int[] {4}, 1) != c, "a picture handed out is not shared any more");
        System.out.println("texture share checks passed");
    }

    private static void check(boolean ok, String what) {
        if (!ok) throw new AssertionError(what);
    }

    public static void main(String[] args) {
        run();
    }
}
