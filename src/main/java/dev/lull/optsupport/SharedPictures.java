package dev.lull.optsupport;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.BiPredicate;
import java.util.function.Consumer;
import java.util.function.UnaryOperator;

/**
 * Equal pictures that wait for their user are held once. Only for pictures nothing else refers to: the last user gets
 * the held one itself, every earlier one a copy of it, so each user owns what it takes and may write into it.
 */
public final class SharedPictures<P> {
    public static final class Holder<P> {
        private final P picture;
        private final int hash;
        private int users = 1;

        private Holder(P picture, int hash) {
            this.picture = picture;
            this.hash = hash;
        }

        /** whether this very picture is the held one (false: it was a duplicate, and was closed) */
        public boolean holds(P p) {
            return picture == p;
        }
    }

    private final Map<Integer, List<Holder<P>>> held = new HashMap<>();
    private final BiPredicate<P, P> same;
    private final UnaryOperator<P> copy;
    private final Consumer<P> close;

    public SharedPictures(BiPredicate<P, P> same, UnaryOperator<P> copy, Consumer<P> close) {
        this.same = same;
        this.copy = copy;
        this.close = close;
    }

    /** takes ownership of the picture: an equal one already held gets one more user and this one is closed */
    public synchronized Holder<P> add(P picture, int hash) {
        List<Holder<P>> bucket = held.computeIfAbsent(hash, h -> new ArrayList<>(1));
        for (Holder<P> h : bucket) {
            if (!same.test(h.picture, picture)) continue;
            h.users++;
            close.accept(picture);
            return h;
        }
        Holder<P> h = new Holder<>(picture, hash);
        bucket.add(h);
        return h;
    }

    /** one user's picture, to own; each user calls this or {@link #drop} once */
    public synchronized P take(Holder<P> h) {
        if (h.users > 1) {
            P own = copy.apply(h.picture);
            h.users--;
            return own;
        }
        forget(h);
        return h.picture;
    }

    /** one user no longer wants its picture */
    public synchronized void drop(Holder<P> h) {
        if (h.users > 1) {
            h.users--;
            return;
        }
        forget(h);
        close.accept(h.picture);
    }

    private void forget(Holder<P> h) {
        h.users = 0;
        List<Holder<P>> bucket = held.get(h.hash);
        bucket.remove(h);
        if (bucket.isEmpty()) held.remove(h.hash);
    }
}
