/* TransGram site: English texts and the pure helpers main.js uses. Chinese lives in index.html. */
(function (root) {
  "use strict";

  const EN = {
    "meta.title": "TransGram · A gentle, accessible unofficial Telegram client",
    "meta.description": "TransGram is an unofficial Android client built on Telegram's open-source code, with a soft blue-pink-white theme, side-by-side translation, link de-tracking and great support for screen readers and low vision.",
    "nav.skip": "Skip to main content",
    "nav.label": "Page sections",
    "nav.features": "Features",
    "nav.a11y": "Accessibility",
    "nav.download": "Download",
    "lang.label": "Language",
    "hero.eyebrow": "Chat, made for everyone",
    "hero.lead": "A gentle, easy-to-use Telegram client that works great with screen readers",
    "hero.download": "Download for Android",
    "hero.source": "View source code",
    "hero.meta": "Version 13.2.2 · Android 6.0 or later · arm64 only",
    "hero.phoneLabel": "Illustration of a TransGram chat: a Japanese message with its English translation below",
    "chat.status": "online",
    "chat.msg1": "Stargazing tonight?",
    "chat.msg2tr": "The sky is so clear tonight",
    "chat.msg3": "Yes! I'll bring snacks",
    "chat.input": "Message",
    "notice": "TransGram is an unofficial client built on Telegram's open-source code. It isn't affiliated with Telegram.",
    "features.kicker": "Features",
    "features.title": "Everyday chats, a little kinder",
    "features.lead": "Everything you know from Telegram, plus these small touches.",
    "f1.chip": "Look",
    "f1.title": "A soft blue, pink and white look",
    "f1.body": "Soft blue, pink and white out of the box, with rounder bubbles, buttons and dialogs. There's a day and a night version.",
    "f2.chip": "Translation",
    "f2.title": "Side-by-side translation",
    "f2.body": "Translated messages keep the original on top and the translation below, so you can read both at once.",
    "f3.chip": "Peace of mind",
    "f3.title": "18+ media mask",
    "f3.body": "When turned on, photos and videos in groups and channels marked 18+ stay covered until you tap them. Off by default, and it never bypasses Telegram's own age checks.",
    "f4.chip": "Privacy",
    "f4.title": "Links without trackers",
    "f4.body": "Strips common tracking parameters before a link is sent. Short links from Bilibili, Xiaohongshu, Douyin and more are expanded first (this opens the short-link site once), then cleaned. You can turn it off in Settings.",
    "f5.chip": "Tools",
    "f5.title": "Handy details",
    "f5.body": "See user IDs and data centers on profiles, open message details, show full view and member counts instead of “1.2K”, and resend someone's message with one tap.",
    "f6.chip": "Accounts",
    "f6.title": "Up to 4 accounts",
    "f6.body": "Stay signed in to up to 4 accounts and switch any time. No Premium needed.",
    "a11y.kicker": "Accessibility",
    "a11y.title": "Everyone deserves a good chat",
    "a11y.lead": "Carefully built for blind and low-vision users. These features are off by default. Turn them on in Settings → Accessibility.",
    "a1.title": "TalkBack screen reading",
    "a1.body": "Messages are read in brief, standard or detailed style. Links, poll options, bot buttons and to-do items inside a bubble can each be focused and used on their own.",
    "a2.title": "Offline text recognition",
    "a2.body": "Text in images is recognized on your phone and read aloud. Images are never uploaded. The model downloads only when you need it, and you can delete it any time. Requires Android 7.0 or later.",
    "a3.title": "Low-vision mode",
    "a3.body": "Larger message and interface text, bigger controls, clear focus outlines and black-and-white high-contrast chats. Works without TalkBack.",
    "footer.tagline": "An unofficial Telegram client made for everyone.",
    "footer.navLabel": "Footer links",
    "footer.privacy": "Privacy Policy",
    "footer.terms": "Terms of Service",
    "footer.source": "Source code",
    "footer.license": "License: GPL-2.0 (same as the official Telegram Android app)",
    "footer.note": "TransGram is an unofficial client built on Telegram's open-source code and isn't affiliated with Telegram. Telegram's own Privacy Policy and Terms of Service apply.",
  };

  /** "zh" or "en": a saved choice first, then the first browser language, then Chinese. */
  function pickLang(saved, languages) {
    if (saved === "zh" || saved === "en") {
      return saved;
    }
    const first = Array.isArray(languages) && languages.length ? String(languages[0] || "").toLowerCase() : "";
    if (!first) {
      return "zh";
    }
    return first.startsWith("zh") ? "zh" : "en";
  }

  /** "aria-label:nav.label; content:meta.description" -> [{attr, key}, ...]; broken parts are skipped. */
  function parseAttrSpec(spec) {
    return String(spec || "")
      .split(";")
      .map((part) => {
        const colon = part.indexOf(":");
        return colon < 0 ? null : { attr: part.slice(0, colon).trim(), key: part.slice(colon + 1).trim() };
      })
      .filter((pair) => pair && pair.attr && pair.key);
  }

  root.TransGramI18n = { EN, pickLang, parseAttrSpec };
})(typeof window !== "undefined" ? window : globalThis);
