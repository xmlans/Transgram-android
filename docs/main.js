/* TransGram site: repository links and the Chinese / English switch. */
(function () {
  "use strict";

  // The only place to change: your GitHub repository (index.html holds the same address for visitors without JS).
  const CONFIG = {
    repoUrl: "https://github.com/xmlans/Transgram-android",
  };

  const STORAGE_KEY = "transgram-lang";
  let I18N = null;

  function readSaved() {
    try {
      return localStorage.getItem(STORAGE_KEY);
    } catch (e) {
      return null; // private mode or blocked storage: fall back to the browser language
    }
  }

  function save(lang) {
    try {
      localStorage.setItem(STORAGE_KEY, lang);
    } catch (e) {
      // not remembered this time; the page still works
    }
  }

  function applyLinks() {
    const repo = CONFIG.repoUrl.replace(/\/+$/, "");
    document.querySelectorAll("[data-link]").forEach((link) => {
      const kind = link.getAttribute("data-link");
      if (kind === "releases") {
        link.href = repo + "/releases/latest";
      } else if (kind === "repo") {
        link.href = repo;
      }
    });
  }

  // Every translatable text or attribute, with its Chinese original from the HTML.
  const entries = [];

  function collect() {
    document.querySelectorAll("[data-i18n]").forEach((el) => {
      entries.push({ el, attr: null, key: el.getAttribute("data-i18n"), zh: el.textContent });
    });
    document.querySelectorAll("[data-i18n-attr]").forEach((el) => {
      I18N.parseAttrSpec(el.getAttribute("data-i18n-attr")).forEach((pair) => {
        entries.push({ el, attr: pair.attr, key: pair.key, zh: el.getAttribute(pair.attr) || "" });
      });
    });
  }

  function apply(lang) {
    entries.forEach((entry) => {
      const english = I18N.EN[entry.key];
      const value = lang === "en" && typeof english === "string" ? english : entry.zh;
      if (entry.attr) {
        entry.el.setAttribute(entry.attr, value);
      } else {
        entry.el.textContent = value;
      }
    });
    document.documentElement.lang = lang === "en" ? "en" : "zh-CN";
    document.querySelectorAll("[data-lang]").forEach((button) => {
      button.setAttribute("aria-pressed", String(button.getAttribute("data-lang") === lang));
    });
  }

  function init() {
    applyLinks(); // works even if i18n.js failed to load
    I18N = window.TransGramI18n;
    if (!I18N) {
      return; // no translations: keep the Chinese page and leave the switch hidden
    }
    collect();
    const languages = navigator.languages && navigator.languages.length ? navigator.languages : [navigator.language];
    apply(I18N.pickLang(readSaved(), Array.from(languages)));
    document.querySelectorAll("[data-lang]").forEach((button) => {
      button.addEventListener("click", () => {
        const lang = button.getAttribute("data-lang");
        apply(lang);
        save(lang);
      });
    });
    document.querySelectorAll("[data-lang-switch]").forEach((el) => el.removeAttribute("hidden"));
  }

  if (document.readyState === "loading") {
    document.addEventListener("DOMContentLoaded", init);
  } else {
    init();
  }
})();
