package org.transgram.info;

import org.telegram.messenger.FileLog;
import org.telegram.messenger.SendMessagesHelper;
import org.telegram.messenger.SharedConfig;
import org.telegram.tgnet.TLObject;
import org.telegram.tgnet.TLRPC;

import java.util.ArrayList;

/** TransGram: runs {@link LinkCleaner} on every outgoing message (spec 2026-11-15 §3.5.1). */
public final class LinkCleanHook {
    private LinkCleanHook() {
    }

    public static void apply(SendMessagesHelper.SendMessageParams p) {
        if (p == null || !SharedConfig.tgCleanLinks) {
            return;
        }
        if (p.retryMessageObject != null || p.game != null || p.invoice != null) {
            return;
        }
        if (p.params != null && p.params.containsKey("query_id")) {
            return; // inline bot result: the bot owns the text
        }
        if (!mayHaveLinks(p)) {
            return; // ordinary sends skip the entity copies below
        }
        try {
            // Forwards into secret chats pass the source message's own entity objects: only ever change copies.
            ArrayList<TLRPC.MessageEntity> ents = copyOf(p.entities);
            if (p.entities != null && ents == null) {
                return; // an entity we cannot copy: send unchanged
            }
            // Entities belong to the caption when there is one, otherwise to the message text.
            boolean entitiesOnCaption = p.caption != null;
            if (p.caption != null) {
                LinkCleaner.Result r = LinkCleaner.cleanText(p.caption, ents);
                if (r.changed) {
                    p.caption = r.text;
                    p.entities = ents;
                }
            }
            if (p.message != null) {
                LinkCleaner.Result r = LinkCleaner.cleanText(p.message, entitiesOnCaption ? null : ents);
                if (r.changed) {
                    p.message = r.text;
                    if (!entitiesOnCaption) {
                        p.entities = ents;
                    }
                }
            }
            // The link preview is sent with its own URL (SendMessagesHelper ~5379), clean it too. Its WebPage is the
            // same object the input field's preview shows, so change a copy.
            if (p.mediaWebPage != null && p.mediaWebPage.webpage != null && p.mediaWebPage.webpage.url != null) {
                String clean = LinkCleaner.cleanUrl(p.mediaWebPage.webpage.url);
                if (clean != p.mediaWebPage.webpage.url) {
                    TLRPC.MessageMedia copy = TLObject.deepCopy(p.mediaWebPage, TLRPC.MessageMedia::TLdeserialize);
                    if (copy instanceof TLRPC.TL_messageMediaWebPage && copy.webpage != null) {
                        copy.webpage.url = clean;
                        p.mediaWebPage = (TLRPC.TL_messageMediaWebPage) copy;
                    }
                }
            }
            if (p.webPage != null && p.webPage.url != null) {
                String clean = LinkCleaner.cleanUrl(p.webPage.url);
                if (clean != p.webPage.url) {
                    // forwards from my name pass the source message's own preview object: change a copy
                    TLRPC.WebPage copy = TLObject.deepCopy(p.webPage, TLRPC.WebPage::TLdeserialize);
                    if (copy != null) {
                        copy.url = clean;
                        p.webPage = copy;
                    }
                }
            }
        } catch (Throwable t) {
            FileLog.e(t); // never block sending because of cleaning
        }
    }

    /** Cheap check: LinkCleaner only touches http(s) links in the text, text-url entities and the link preview. */
    private static boolean mayHaveLinks(SendMessagesHelper.SendMessageParams p) {
        if (p.mediaWebPage != null || p.webPage != null) {
            return true;
        }
        if (p.message != null && p.message.contains("://") || p.caption != null && p.caption.contains("://")) {
            return true;
        }
        if (p.entities != null) {
            for (TLRPC.MessageEntity e : p.entities) {
                if (e instanceof TLRPC.TL_messageEntityTextUrl) {
                    return true;
                }
            }
        }
        return false;
    }

    /** Deep copies of the entities, or null if one of them cannot be copied. */
    private static ArrayList<TLRPC.MessageEntity> copyOf(ArrayList<TLRPC.MessageEntity> list) {
        if (list == null) {
            return null;
        }
        ArrayList<TLRPC.MessageEntity> out = new ArrayList<>(list.size());
        for (TLRPC.MessageEntity e : list) {
            TLRPC.MessageEntity c = TLObject.deepCopy(e, TLRPC.MessageEntity::TLdeserialize);
            if (c == null) {
                return null;
            }
            c.url = e.url; // messageEntityUrl keeps its url only in memory
            if (c instanceof TLRPC.TL_messageEntityCustomEmoji && e instanceof TLRPC.TL_messageEntityCustomEmoji) {
                ((TLRPC.TL_messageEntityCustomEmoji) c).document = ((TLRPC.TL_messageEntityCustomEmoji) e).document; // memory-only
            }
            out.add(c);
        }
        return out;
    }
}
