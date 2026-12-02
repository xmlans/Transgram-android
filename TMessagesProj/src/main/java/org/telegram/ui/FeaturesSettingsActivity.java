package org.telegram.ui;

import static org.telegram.messenger.LocaleController.getString;

import android.content.Context;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;

import org.telegram.messenger.R;
import org.telegram.messenger.SharedConfig;
import org.telegram.ui.ActionBar.ActionBar;
import org.telegram.ui.ActionBar.BackDrawable;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.Components.LayoutHelper;
import org.telegram.ui.Components.UItem;
import org.telegram.ui.Components.UniversalAdapter;
import org.telegram.ui.Components.UniversalRecyclerView;

import java.util.ArrayList;

/** TransGram: "Features" page — translation, 18+ masking, info display, message menu and link cleaning. */
public class FeaturesSettingsActivity extends BaseFragment {
    private static final int ID_BILINGUAL = 1;
    private static final int ID_NSFW = 2;
    private static final int ID_PROFILE_ID_DC = 3;
    private static final int ID_EXACT_NUMBERS = 4;
    private static final int ID_MENU_DETAILS = 5;
    private static final int ID_MENU_REPEAT = 6;
    private static final int ID_CLEAN_LINKS = 7;

    private UniversalRecyclerView listView;

    @Override
    public View createView(Context context) {
        actionBar.setBackButtonDrawable(new BackDrawable(false));
        actionBar.setAllowOverlayTitle(true);
        actionBar.setTitle(getString(R.string.TgFeatures));
        actionBar.setActionBarMenuOnItemClick(new ActionBar.ActionBarMenuOnItemClick() {
            @Override
            public void onItemClick(int id) {
                if (id == -1) finishFragment();
            }
        });

        FrameLayout content = new FrameLayout(context);
        content.setBackgroundColor(Theme.getColor(Theme.key_windowBackgroundGray, resourceProvider));
        listView = new UniversalRecyclerView(this, this::fillItems, this::onClick, (item, view, position, x, y) -> false);
        content.addView(listView, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, LayoutHelper.MATCH_PARENT, Gravity.FILL));
        return fragmentView = content;
    }

    private void fillItems(ArrayList<UItem> items, UniversalAdapter adapter) {
        items.add(UItem.asHeader(getString(R.string.TransGramSettings)));
        items.add(UItem.asCheck(ID_BILINGUAL, getString(R.string.TransGramBilingual)).setChecked(SharedConfig.bilingualTranslation));
        items.add(UItem.asShadow(getString(R.string.TransGramBilingualInfo)));
        items.add(UItem.asCheck(ID_NSFW, getString(R.string.TransGramNsfwProtection)).setChecked(SharedConfig.nsfwProtection));
        items.add(UItem.asShadow(getString(R.string.TransGramNsfwProtectionInfo)));

        items.add(UItem.asHeader(getString(R.string.TgInfoHeader)));
        items.add(UItem.asCheck(ID_PROFILE_ID_DC, getString(R.string.TgProfileIdDc)).setChecked(SharedConfig.tgProfileIdDc));
        items.add(UItem.asShadow(getString(R.string.TgProfileIdDcInfo)));
        items.add(UItem.asCheck(ID_EXACT_NUMBERS, getString(R.string.TgExactNumbers)).setChecked(SharedConfig.tgExactNumbers));
        items.add(UItem.asShadow(getString(R.string.TgExactNumbersInfo)));

        items.add(UItem.asHeader(getString(R.string.TgMenuHeader)));
        items.add(UItem.asCheck(ID_MENU_DETAILS, getString(R.string.TgMenuDetails)).setChecked(SharedConfig.tgMenuDetails));
        items.add(UItem.asCheck(ID_MENU_REPEAT, getString(R.string.TgMenuRepeat)).setChecked(SharedConfig.tgMenuRepeat));
        items.add(UItem.asShadow(getString(R.string.TgMenuInfo)));

        items.add(UItem.asHeader(getString(R.string.TgPrivacyHeader)));
        items.add(UItem.asCheck(ID_CLEAN_LINKS, getString(R.string.TgCleanLinks)).setChecked(SharedConfig.tgCleanLinks));
        items.add(UItem.asShadow(getString(R.string.TgCleanLinksInfo)));

        items.add(UItem.asShadow(getString(R.string.TransGramSettingsInfo)));
    }

    private void onClick(UItem item, View view, int position, float x, float y) {
        switch (item.id) {
            case ID_BILINGUAL:
                SharedConfig.toggleBilingualTranslation();
                break;
            case ID_NSFW:
                SharedConfig.toggleNsfwProtection();
                break;
            case ID_PROFILE_ID_DC:
                SharedConfig.toggleTgProfileIdDc();
                break;
            case ID_EXACT_NUMBERS:
                SharedConfig.toggleTgExactNumbers();
                break;
            case ID_MENU_DETAILS:
                SharedConfig.toggleTgMenuDetails();
                break;
            case ID_MENU_REPEAT:
                SharedConfig.toggleTgMenuRepeat();
                break;
            case ID_CLEAN_LINKS:
                SharedConfig.toggleTgCleanLinks();
                break;
            default:
                return;
        }
        if (listView != null && listView.adapter != null) listView.adapter.update(true);
    }
}
