package org.transgram.simple;

/** What simple mode hides, as bits of one saved number. Pure Java: no Android classes. */
public final class SimpleParts {
    /** Add new parts at the end: the position is the saved bit. */
    public enum Part { NEWS, WALLET, GIFTS, STORIES }

    private static final int ALL = (1 << Part.values().length) - 1;

    private SimpleParts() {}

    public static boolean hides(int mask, Part p) {
        return (mask & bit(p)) != 0;
    }

    public static boolean hidesAll(int mask) {
        return (mask & ALL) == ALL;
    }

    public static int toggle(int mask, Part p) {
        return mask ^ bit(p);
    }

    public static int toggleAll(int mask) {
        return hidesAll(mask) ? 0 : ALL;
    }

    private static int bit(Part p) {
        return 1 << p.ordinal();
    }
}
