package org.transgram.simple;

import org.telegram.messenger.NotificationCenter;
import org.telegram.messenger.SharedConfig;
import org.telegram.messenger.UserConfig;

/**
 * Simple mode: hides the News tab, the wallet, gifts and stories. Only entry points disappear — nothing is deleted,
 * received gifts and story messages in chats still open, and the log-out check for an unsaved wallet stays.
 * Sponsored messages are not touched (Telegram's API terms require them).
 */
public final class SimpleMode {
    private SimpleMode() {}

    public static boolean hides(SimpleParts.Part p) {
        return SimpleParts.hides(SharedConfig.tgHiddenParts, p);
    }

    public static boolean news() { return hides(SimpleParts.Part.NEWS); }
    public static boolean wallet() { return hides(SimpleParts.Part.WALLET); }
    public static boolean gifts() { return hides(SimpleParts.Part.GIFTS); }
    public static boolean stories() { return hides(SimpleParts.Part.STORIES); }

    public static boolean hidesAll() {
        return SimpleParts.hidesAll(SharedConfig.tgHiddenParts);
    }

    public static void toggle(SimpleParts.Part p) {
        apply(SimpleParts.toggle(SharedConfig.tgHiddenParts, p));
    }

    public static void toggleAll() {
        apply(SimpleParts.toggleAll(SharedConfig.tgHiddenParts));
    }

    private static void apply(int mask) {
        SharedConfig.setTgHiddenParts(mask);
        for (int a = 0; a < UserConfig.MAX_ACCOUNT_COUNT; a++) {
            if (!UserConfig.getInstance(a).isClientActivated()) continue;
            NotificationCenter nc = NotificationCenter.getInstance(a);
            nc.postNotificationName(NotificationCenter.callTabsVisibleToggled); // the main tabs check News again
            nc.postNotificationName(NotificationCenter.storiesEnabledUpdate);
            nc.postNotificationName(NotificationCenter.storiesUpdated);
        }
    }
}
