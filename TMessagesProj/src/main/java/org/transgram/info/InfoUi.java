package org.transgram.info;

import static org.telegram.messenger.LocaleController.formatString;
import static org.telegram.messenger.LocaleController.getString;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.R;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.Components.BulletinFactory;

/** TransGram: UI helpers shared by the profile row and the details page (spec 2026-11-15). */
public final class InfoUi {
    private InfoUi() {
    }

    /** "DC5 Singapore"; "DC7" for unknown numbers; "DC unknown" for 0. */
    public static String dcLabel(int dc) {
        if (dc <= 0) {
            return getString(R.string.TgDcUnknown);
        }
        switch (DcInfo.location(dc)) {
            case MIAMI:
                return formatString(R.string.TgDcWithPlace, dc, getString(R.string.TgDcMiami));
            case AMSTERDAM:
                return formatString(R.string.TgDcWithPlace, dc, getString(R.string.TgDcAmsterdam));
            case SINGAPORE:
                return formatString(R.string.TgDcWithPlace, dc, getString(R.string.TgDcSingapore));
            default:
                return "DC" + dc;
        }
    }

    /** Copies the text and shows the small "Copied" bar. */
    public static void copy(BaseFragment fragment, CharSequence text) {
        if (text == null) {
            return;
        }
        AndroidUtilities.addToClipboard(text);
        if (fragment != null) {
            BulletinFactory.of(fragment).createCopyBulletin(getString(R.string.TgCopied)).show();
        }
    }
}
