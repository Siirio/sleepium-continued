package dev.lull.merged.ferritecore;

import it.unimi.dsi.fastutil.Hash;

/** arrays equal when they hold the same objects in the same order */
final class IdentityArrays {
    static final Hash.Strategy<Object[]> STRATEGY = new Hash.Strategy<Object[]>() {
        @Override
        public int hashCode(Object[] array) {
            int hash = 1;
            for (Object element : array) hash = 31 * hash + System.identityHashCode(element);
            return hash;
        }

        @Override
        public boolean equals(Object[] a, Object[] b) {
            if (a == b) return true;
            if (a == null || b == null || a.length != b.length) return false;
            for (int i = 0; i < a.length; i++) if (a[i] != b[i]) return false;
            return true;
        }
    };

    private IdentityArrays() {}
}
