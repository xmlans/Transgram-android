package org.transgram.info;

import static org.telegram.messenger.LocaleController.getString;

import android.content.Context;
import android.view.View;
import android.view.accessibility.AccessibilityNodeInfo;
import android.widget.LinearLayout;
import android.widget.ScrollView;

import org.telegram.messenger.MessageObject;
import org.telegram.messenger.MessagesController;
import org.telegram.messenger.R;
import org.telegram.messenger.UserObject;
import org.telegram.tgnet.TLRPC;
import org.telegram.ui.ActionBar.ActionBar;
import org.telegram.ui.ActionBar.BackDrawable;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.Cells.TextDetailCell;
import org.telegram.ui.Components.LayoutHelper;

import java.util.List;
import java.util.TimeZone;

/** TransGram: "Message details" page opened from the message menu (spec 2026-11-15 §3.2). */
public class MessageDetailsActivity extends BaseFragment {
    private final MessageObject messageObject;

    public MessageDetailsActivity(MessageObject messageObject) {
        this.messageObject = messageObject;
        if (messageObject != null) {
            currentAccount = messageObject.currentAccount; // ChatActivity may run on a non-selected account (chat bubbles)
        }
    }

    @Override
    public View createView(Context context) {
        actionBar.setBackButtonDrawable(new BackDrawable(false));
        actionBar.setAllowOverlayTitle(true);
        actionBar.setTitle(getString(R.string.TgMessageDetailsTitle));
        actionBar.setActionBarMenuOnItemClick(new ActionBar.ActionBarMenuOnItemClick() {
            @Override
            public void onItemClick(int id) {
                if (id == -1) finishFragment();
            }
        });

        ScrollView scrollView = new ScrollView(context);
        scrollView.setBackgroundColor(Theme.getColor(Theme.key_windowBackgroundWhite, resourceProvider));
        LinearLayout list = new LinearLayout(context);
        list.setOrientation(LinearLayout.VERTICAL);
        scrollView.addView(list, new ScrollView.LayoutParams(ScrollView.LayoutParams.MATCH_PARENT, ScrollView.LayoutParams.WRAP_CONTENT));

        TLRPC.Message message = messageObject == null ? null : messageObject.messageOwner;
        List<MessageDetails.Row> rows = MessageDetails.build(message, names(), TimeZone.getDefault());
        for (int i = 0; i < rows.size(); i++) {
            final MessageDetails.Row row = rows.get(i);
            TextDetailCell cell = new TextDetailCell(context, resourceProvider, true, false);
            cell.setTextAndValue(row.value, label(row.field), i < rows.size() - 1);
            cell.setContentDescriptionValueFirst(true);
            cell.setBackground(Theme.getSelectorDrawable(false));
            cell.setOnClickListener(v -> InfoUi.copy(this, row.copy));
            cell.setAccessibilityDelegate(new View.AccessibilityDelegate() {
                @Override
                public void onInitializeAccessibilityNodeInfo(View host, AccessibilityNodeInfo info) {
                    super.onInitializeAccessibilityNodeInfo(host, info);
                    // TalkBack says "double tap to copy" instead of a bare "double tap to activate"
                    info.addAction(new AccessibilityNodeInfo.AccessibilityAction(AccessibilityNodeInfo.ACTION_CLICK, getString(R.string.Copy)));
                }
            });
            list.addView(cell, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT));
        }
        fragmentView = scrollView;
        return fragmentView;
    }

    private MessageDetails.Names names() {
        final MessagesController controller = getMessagesController();
        return new MessageDetails.Names() {
            @Override
            public String user(long id) {
                TLRPC.User user = controller.getUser(id);
                return user == null ? null : UserObject.getUserName(user);
            }

            @Override
            public String chat(long id) {
                TLRPC.Chat chat = controller.getChat(id);
                return chat == null ? null : chat.title;
            }

            @Override
            public String username(long id) {
                TLRPC.User user = controller.getUser(id);
                return user == null ? null : UserObject.getPublicUsername(user);
            }

            @Override
            public String dcLabel(int dc) {
                return InfoUi.dcLabel(dc);
            }
        };
    }

    private static String label(MessageDetails.Field field) {
        switch (field) {
            case MESSAGE_ID: return getString(R.string.TgDetailMessageId);
            case CHAT_ID: return getString(R.string.TgDetailChatId);
            case SENDER: return getString(R.string.TgDetailSender);
            case SIGNATURE: return getString(R.string.TgDetailSignature);
            case DATE: return getString(R.string.TgDetailDate);
            case EDITED: return getString(R.string.TgDetailEdited);
            case FORWARD_FROM: return getString(R.string.TgDetailForwardFrom);
            case FORWARD_DATE: return getString(R.string.TgDetailForwardDate);
            case FORWARD_POST_ID: return getString(R.string.TgDetailForwardPost);
            case SAVED_FROM: return getString(R.string.TgDetailSavedFrom);
            case REPLY_TO: return getString(R.string.TgDetailReplyTo);
            case REPLY_CHAT: return getString(R.string.TgDetailReplyChat);
            case VIA_BOT: return getString(R.string.TgDetailViaBot);
            case FILE_NAME: return getString(R.string.TgDetailFileName);
            case FILE_SIZE: return getString(R.string.TgDetailFileSize);
            case FILE_TYPE: return getString(R.string.TgDetailFileType);
            case DIMENSIONS: return getString(R.string.TgDetailDimensions);
            case DURATION: return getString(R.string.TgDetailDuration);
            case FILE_DC: return getString(R.string.TgDetailFileDc);
            case VIEWS: return getString(R.string.TgDetailViews);
            case FORWARDS: return getString(R.string.TgDetailForwards);
            default: return "";
        }
    }
}
