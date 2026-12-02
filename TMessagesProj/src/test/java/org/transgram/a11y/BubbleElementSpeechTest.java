package org.transgram.a11y;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

import org.junit.Test;
import org.transgram.a11y.BubbleElementSpeech.ButtonKind;
import org.transgram.a11y.BubbleElementSpeech.LinkKind;
import org.transgram.a11y.BubbleElementSpeech.PollInfo;

public class BubbleElementSpeechTest {
    private static final SpeechFormat ZH = new SpeechFormatZh();
    private static final SpeechFormat EN = new SpeechFormatEn();
    private static final SpeechPreset BRIEF = SpeechPreset.BRIEF;
    private static final SpeechPreset STD = SpeechPreset.STANDARD;
    private static final SpeechPreset VERBOSE = SpeechPreset.VERBOSE;

    @Test public void linkTypesInChinese() {
        assertEquals("@小明，提到", BubbleElementSpeech.link("@小明", "@xiaoming", LinkKind.MENTION, STD, ZH));
        assertEquals("#新闻，话题", BubbleElementSpeech.link("#新闻", "#新闻", LinkKind.HASHTAG, STD, ZH));
        assertEquals("/start，命令", BubbleElementSpeech.link("/start", "/start", LinkKind.COMMAND, STD, ZH));
        assertEquals("+86 138 0000，电话", BubbleElementSpeech.link("+86 138 0000", "tel:+861380000", LinkKind.PHONE, STD, ZH));
        assertEquals("a@b.com，邮箱", BubbleElementSpeech.link("a@b.com", "mailto:a@b.com", LinkKind.EMAIL, STD, ZH));
        assertEquals("example.com，链接", BubbleElementSpeech.link("example.com", "https://example.com", LinkKind.LINK, STD, ZH));
    }

    @Test public void linkAddsSiteWhenTextDiffers() {
        assertEquals("点这里，链接，打开 example.com",
                BubbleElementSpeech.link("点这里", "https://www.example.com/a?b=1", LinkKind.LINK, STD, ZH));
        assertEquals("点这里，链接，打开 example.com",
                BubbleElementSpeech.link("点这里", "https://www.example.com/a?b=1", LinkKind.LINK, VERBOSE, ZH));
        assertEquals("点这里，链接",
                BubbleElementSpeech.link("点这里", "https://www.example.com/a?b=1", LinkKind.LINK, BRIEF, ZH));
        // the site is only added for web links
        assertEquals("@小明，提到", BubbleElementSpeech.link("@小明", "https://t.me/xiaoming", LinkKind.MENTION, STD, ZH));
    }

    @Test public void linkWhoseTextIsTheAddressHasNoSite() {
        assertEquals("example.com/abc，链接",
                BubbleElementSpeech.link("example.com/abc", "https://example.com/abc", LinkKind.LINK, STD, ZH));
        assertEquals("example.com/very-long-p…，链接",
                BubbleElementSpeech.link("example.com/very-long-p…", "https://example.com/very-long-path", LinkKind.LINK, STD, ZH));
        assertEquals("HTTPS://WWW.Example.com/，链接",
                BubbleElementSpeech.link("HTTPS://WWW.Example.com/", "https://example.com", LinkKind.LINK, STD, ZH));
        // no usable address: nothing to add
        assertEquals("点这里，链接", BubbleElementSpeech.link("点这里", null, LinkKind.LINK, STD, ZH));
    }

    @Test public void lookAlikeTextStillSaysTheRealSite() {
        assertEquals("example.com，链接，打开 example.com.evil.com",
                BubbleElementSpeech.link("example.com", "https://example.com.evil.com/x", LinkKind.LINK, STD, ZH));
        assertEquals("example.com，链接，打开 evil.com",
                BubbleElementSpeech.link("example.com", "https://example.com@evil.com/", LinkKind.LINK, STD, ZH));
        assertEquals("e，链接，打开 google.com.evil.com",
                BubbleElementSpeech.link("e", "https://google.com.evil.com", LinkKind.LINK, STD, ZH));
        assertEquals("evil.com", BubbleElementSpeech.host("https://evil.com\\@example.com/"));
        assertEquals("example.com", BubbleElementSpeech.host("https://example.com./a"));
    }

    @Test public void linkInEnglish() {
        assertEquals("click here, link, opens example.com",
                BubbleElementSpeech.link("click here", "https://example.com", LinkKind.LINK, STD, EN));
        assertEquals("@ann, mention", BubbleElementSpeech.link("@ann", "@ann", LinkKind.MENTION, STD, EN));
    }

    @Test public void hostExtraction() {
        assertEquals("example.com", BubbleElementSpeech.host("https://user@www.Example.com:8080/p?q=1#f"));
        assertEquals("example.org", BubbleElementSpeech.host("example.org/x"));
        assertEquals("sub.example.org", BubbleElementSpeech.host("http://sub.example.org"));
        assertNull(BubbleElementSpeech.host("mailto:a@b.com"));
        assertNull(BubbleElementSpeech.host("tel:+86"));
        assertNull(BubbleElementSpeech.host("tg://resolve?domain=x"));
        assertNull(BubbleElementSpeech.host("localhost:8080"));
        assertNull(BubbleElementSpeech.host("not a url"));
        assertNull(BubbleElementSpeech.host(null));
    }

    @Test public void buttonTypesInChinese() {
        assertEquals("官网，打开网页 example.com", BubbleElementSpeech.button("官网", ButtonKind.URL, "https://www.example.com/x", false, false, STD, ZH));
        assertEquals("开始，打开小程序", BubbleElementSpeech.button("开始", ButtonKind.WEB_APP, null, false, false, STD, ZH));
        assertEquals("加入，邀请", BubbleElementSpeech.button("加入", ButtonKind.INVITE, "https://t.me/+abc", false, false, STD, ZH));
        assertEquals("分享，内联模式", BubbleElementSpeech.button("分享", ButtonKind.SWITCH_INLINE, null, false, false, STD, ZH));
        assertEquals("选群，选择聊天", BubbleElementSpeech.button("选群", ButtonKind.REQUEST_PEER, null, false, false, STD, ZH));
        assertEquals("支付 ¥9.9，付款", BubbleElementSpeech.button("支付 ¥9.9", ButtonKind.BUY, null, false, false, STD, ZH));
        assertEquals("复制，复制文字", BubbleElementSpeech.button("复制", ButtonKind.COPY, null, false, false, STD, ZH));
        assertEquals("玩，打开游戏", BubbleElementSpeech.button("玩", ButtonKind.GAME, null, false, false, STD, ZH));
        assertEquals("登录，登录网站", BubbleElementSpeech.button("登录", ButtonKind.URL_AUTH, null, false, false, STD, ZH));
        assertEquals("作者，打开资料", BubbleElementSpeech.button("作者", ButtonKind.USER_PROFILE, null, false, false, STD, ZH));
        assertEquals("过期，不可用", BubbleElementSpeech.button("过期", ButtonKind.DISABLED, null, false, false, STD, ZH));
        assertEquals("确定", BubbleElementSpeech.button("确定", ButtonKind.PLAIN, null, false, false, STD, ZH));
    }

    @Test public void buttonStatesAndBriefPreset() {
        assertEquals("开始，打开小程序，已锁定，加载中", BubbleElementSpeech.button("开始", ButtonKind.WEB_APP, null, true, true, STD, ZH));
        assertEquals("确定，加载中", BubbleElementSpeech.button("确定", ButtonKind.PLAIN, null, false, true, STD, ZH));
        assertEquals("官网，打开网页", BubbleElementSpeech.button("官网", ButtonKind.URL, "https://example.com", false, false, BRIEF, ZH));
        assertEquals("官网，打开网页，已锁定", BubbleElementSpeech.button("官网", ButtonKind.URL, "https://example.com", true, false, BRIEF, ZH));
        // an address without a host keeps just the type
        assertEquals("链接，打开网页", BubbleElementSpeech.button("链接", ButtonKind.URL, "tg://resolve?domain=x", false, false, STD, ZH));
    }

    @Test public void buttonInEnglish() {
        assertEquals("Site, opens web page example.com", BubbleElementSpeech.button("Site", ButtonKind.URL, "https://example.com", false, false, STD, EN));
        assertEquals("Pay, payment, locked, loading", BubbleElementSpeech.button("Pay", ButtonKind.BUY, null, true, true, STD, EN));
    }

    @Test public void pollSummaryByPreset() {
        PollInfo p = new PollInfo();
        p.multiple = true;
        p.anonymous = true;
        p.closed = true;
        p.voted = true;
        p.totalVoters = 12;
        assertEquals("多选", BubbleElementSpeech.pollSummary(p, BRIEF, ZH));
        assertEquals("多选，匿名，已截止，你已投票", BubbleElementSpeech.pollSummary(p, STD, ZH));
        assertEquals("多选，匿名，已截止，你已投票，共 12 人投票", BubbleElementSpeech.pollSummary(p, VERBOSE, ZH));

        PollInfo single = new PollInfo();
        assertEquals("", BubbleElementSpeech.pollSummary(single, BRIEF, ZH));
        assertEquals("", BubbleElementSpeech.pollSummary(single, STD, ZH));

        PollInfo quiz = new PollInfo();
        quiz.quiz = true;
        quiz.multiple = true; // a quiz is spoken as a quiz even if the flag is set
        quiz.totalVoters = 1;
        assertEquals("测验", BubbleElementSpeech.pollSummary(quiz, BRIEF, ZH));
        assertEquals("quiz, 1 voter", BubbleElementSpeech.pollSummary(quiz, VERBOSE, EN));
    }

    @Test public void pollOptionByPreset() {
        assertEquals("红色", BubbleElementSpeech.pollOption("红色", 2, 4, false, 0, 0, false, BRIEF, ZH));
        assertEquals("红色，第 2 项，共 4 项", BubbleElementSpeech.pollOption("红色", 2, 4, false, 0, 0, false, STD, ZH));
        assertEquals("红色，30%", BubbleElementSpeech.pollOption("红色", 2, 4, true, 30, 12, true, BRIEF, ZH));
        assertEquals("红色，第 2 项，共 4 项，30%，你的选择", BubbleElementSpeech.pollOption("红色", 2, 4, true, 30, 12, true, STD, ZH));
        assertEquals("红色，第 2 项，共 4 项，30%，你的选择，12 票", BubbleElementSpeech.pollOption("红色", 2, 4, true, 30, 12, true, VERBOSE, ZH));
        assertEquals("蓝色，第 3 项，共 4 项，5%，1 票", BubbleElementSpeech.pollOption("蓝色", 3, 4, true, 5, 1, false, VERBOSE, ZH));
    }

    @Test public void pollOptionInEnglish() {
        assertEquals("Red, item 2 of 4, 30%, your choice, 1 vote", BubbleElementSpeech.pollOption("Red", 2, 4, true, 30, 1, true, VERBOSE, EN));
        assertEquals("Blue, item 1 of 4, 0%, 0 votes", BubbleElementSpeech.pollOption("Blue", 1, 4, true, 0, 0, false, VERBOSE, EN));
    }

    @Test public void todoByPreset() {
        assertEquals("", BubbleElementSpeech.todoProgress(2, 5, BRIEF, ZH));
        assertEquals("已完成 2 项，共 5 项", BubbleElementSpeech.todoProgress(2, 5, STD, ZH));
        assertEquals("", BubbleElementSpeech.todoProgress(0, 0, STD, ZH));
        assertEquals("买菜，已完成", BubbleElementSpeech.todoItem("买菜", 2, 5, true, "小明", BRIEF, ZH));
        assertEquals("买菜，第 2 项，共 5 项，未完成", BubbleElementSpeech.todoItem("买菜", 2, 5, false, null, STD, ZH));
        assertEquals("买菜，第 2 项，共 5 项，已完成", BubbleElementSpeech.todoItem("买菜", 2, 5, true, "小明", STD, ZH));
        assertEquals("买菜，第 2 项，共 5 项，已完成，由 小明 完成", BubbleElementSpeech.todoItem("买菜", 2, 5, true, "小明", VERBOSE, ZH));
        assertEquals("买菜，第 2 项，共 5 项，已完成", BubbleElementSpeech.todoItem("买菜", 2, 5, true, null, VERBOSE, ZH));
    }

    @Test public void todoInEnglish() {
        assertEquals("2 of 3 done", BubbleElementSpeech.todoProgress(2, 3, STD, EN));
        assertEquals("Buy milk, item 1 of 3, done, done by Ann", BubbleElementSpeech.todoItem("Buy milk", 1, 3, true, "Ann", VERBOSE, EN));
        assertEquals("Buy milk, item 1 of 3, not done", BubbleElementSpeech.todoItem("Buy milk", 1, 3, false, null, VERBOSE, EN));
    }
}
