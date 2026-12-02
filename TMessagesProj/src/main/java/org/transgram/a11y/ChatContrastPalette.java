package org.transgram.a11y;

/** Android-free colors for "high-contrast chats": black and white, following light or dark mode. */
public final class ChatContrastPalette {
    public static final int NONE = 0;
    public static final int BACKGROUND = 1;
    public static final int IN_BUBBLE = 2;
    public static final int IN_SELECTED = 3;
    public static final int OUT_BUBBLE = 4;
    public static final int OUT_SELECTED = 5;
    public static final int SHADOW = 6;
    public static final int IN_TEXT = 7;
    public static final int OUT_TEXT = 8;
    public static final int IN_LINK = 9;
    public static final int OUT_LINK = 10;
    /** Other text and lines drawn on an incoming bubble: kept when already 7:1, else black or white. */
    public static final int IN_FOREGROUND = 11;
    public static final int OUT_FOREGROUND = 12;
    public static final int SERVICE_BACKGROUND = 13;
    public static final int SERVICE_PRESSED = 14;
    public static final int SERVICE_TEXT = 15;

    static final int WHITE = 0xffffffff;
    static final int BLACK = 0xff000000;
    static final int LIGHT_GRAY = 0xffdddddd;
    static final int DARK_GRAY = 0xff333333;
    // 7:1 also on the gray of a selected bubble (#dddddd / #333333), not only on white / black
    static final int LINK_ON_WHITE = 0xff0022aa;
    static final int LINK_ON_BLACK = 0xffb3d1ff;

    private ChatContrastPalette() {}

    public static int color(int role, int original, boolean dark) {
        switch (role) {
            case BACKGROUND: return dark ? BLACK : WHITE;
            case IN_BUBBLE: return inBubble(dark);
            case IN_SELECTED: return dark ? DARK_GRAY : LIGHT_GRAY;
            case OUT_BUBBLE: return outBubble(dark);
            case OUT_SELECTED: return dark ? LIGHT_GRAY : DARK_GRAY;
            case SHADOW: return 0;
            case IN_TEXT: return textOn(inBubble(dark));
            case OUT_TEXT: return textOn(outBubble(dark));
            case IN_LINK: return linkOn(inBubble(dark));
            case OUT_LINK: return linkOn(outBubble(dark));
            case IN_FOREGROUND: return LowVisionPolicy.readableColor(original, inBubble(dark));
            case OUT_FOREGROUND: return LowVisionPolicy.readableColor(original, outBubble(dark));
            case SERVICE_BACKGROUND: return dark ? WHITE : BLACK;
            case SERVICE_PRESSED: return dark ? LIGHT_GRAY : DARK_GRAY;
            case SERVICE_TEXT: return dark ? BLACK : WHITE;
            default: return original;
        }
    }

    static int inBubble(boolean dark) {
        return dark ? BLACK : WHITE;
    }

    static int outBubble(boolean dark) {
        return dark ? WHITE : BLACK;
    }

    private static int textOn(int bubble) {
        return bubble == WHITE ? BLACK : WHITE;
    }

    private static int linkOn(int bubble) {
        return bubble == WHITE ? LINK_ON_WHITE : LINK_ON_BLACK;
    }
}
