package org.transgram.info;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import org.junit.Test;
import org.telegram.tgnet.TLRPC;

public class LinkCleanerTest {
    private static void cleans(String in, String out) {
        assertEquals(out, LinkCleaner.cleanUrl(in));
        assertSame(out, LinkCleaner.cleanUrl(out)); // cleaning twice changes nothing
    }

    private static void keeps(String url) {
        assertSame(url, LinkCleaner.cleanUrl(url));
    }

    // ---- per platform ----

    @Test public void bilibili() {
        cleans("https://www.bilibili.com/video/BV1GJ411x7h7/?spm_id_from=333.1007.tianma.1-1-1.click&vd_source=0123456789abcdef0123456789abcdef",
                "https://www.bilibili.com/video/BV1GJ411x7h7/");
        cleans("https://m.bilibili.com/video/BV1GJ411x7h7?buvid=XY12345&from_spmid=search.search-result.0.0&is_story_h5=false&mid=12345678&p=2&plat_id=114&share_from=ugc&share_medium=android&share_plat=android&share_session_id=abcd-1234&share_source=COPY&share_tag=s_i&spmid=united.player-video-detail.0.0&timestamp=1700000000&unique_k=AbCdEf&up_id=987654&t=95",
                "https://m.bilibili.com/video/BV1GJ411x7h7?p=2&t=95");
    }

    @Test public void bilibiliContentPagesKeepOnlyPartAndTime() {
        // the shape b23.tv redirects to; unknown new fields go too, and p=1 is just the first part
        cleans("https://www.bilibili.com/video/BV1GJ411x7h7?p=1&share_medium=android&share_plat=android&share_session_id=abcd&share_source=COPY&share_tag=s_i&spmid=united.player-video-detail.0.0&timestamp=1700000000&unique_k=AbCdEf&up_id=987654&bbid=XY12345&ts=1700000000123&some_new_tracker=1",
                "https://www.bilibili.com/video/BV1GJ411x7h7");
        cleans("https://www.bilibili.com/video/BV1GJ411x7h7/?p=3&t=30&from=search&seid=123", "https://www.bilibili.com/video/BV1GJ411x7h7/?p=3&t=30");
        cleans("https://www.bilibili.com/bangumi/play/ep123456?from_spmid=666.25.episode.0&share_source=COPY&new_field=x",
                "https://www.bilibili.com/bangumi/play/ep123456");
        cleans("https://m.bilibili.com/opus/912345678901234567?share_source=pc_native&anything=1", "https://m.bilibili.com/opus/912345678901234567");
        cleans("https://live.bilibili.com/21452505?broadcast_type=0&is_room_feed=1&live_from=28003&spm_id_from=333.999", "https://live.bilibili.com/21452505");
        cleans("https://space.bilibili.com/2?spm_id_from=333.337.0.0&anything=1", "https://space.bilibili.com/2");
        cleans("https://t.bilibili.com/912345678901234567?share_source=pc_native&anything=1", "https://t.bilibili.com/912345678901234567");
        // pages whose parameters pick what is shown keep them (only known trackers go)
        keeps("https://search.bilibili.com/all?keyword=%E7%8C%AB&order=click");
        keeps("https://www.bilibili.com/festival/2024bnj?bvid=BV1GJ411x7h7");
        keeps("https://www.bilibili.com/list/2?sid=123&oid=456&bvid=BV1GJ411x7h7");
        keeps("https://space.bilibili.com/2/video?tid=0&pn=2&order=pubdate");
        keeps("https://live.bilibili.com/p/eden/area-tags?parentAreaId=2&areaId=86");
        keeps("https://www.bilibili.com/read/mobile?id=12345678"); // the old mobile article link has its id as a parameter
        cleans("https://www.bilibili.com/read/cv12345678?spm_id_from=333.999&anything=1", "https://www.bilibili.com/read/cv12345678");
        cleans("https://space.bilibili.com/2/video?tid=0&spm_id_from=333.1007", "https://space.bilibili.com/2/video?tid=0");
    }

    @Test public void douyinShareLinkFromDeviceReport() {
        // the address v.douyin.com redirected a shared video to on 2026-12-01
        cleans("https://www.iesdouyin.com/share/video/7704743295108648612/?region=US&mid=7654778155022108710&video_share_track_ver=&share_track_info=%7B%22link_description_type%22%3A%22%22%7D&life_share_ext=wyo80n%2FOK4Wb5DZs%2B711YCdiAePD0liQctrb6MTTx5l%2BelHy1XNMbbW92jKBZskxW2vwqAEGgFq4%0AmahR%2BnHN33VS5xQY0lflYQpfBBLnKFx8BKtnH%2B19WXqnG99VxlT%2FcTcVysppbQFjVtySb6MiOhpe%0AhxYnpA25PanAOAOW99E%3D%0A&life_anchor_type=2&app=aweme&ug_share_id=a0c6c9ecc2a97_1796103102741&activity_info=%7B%22social_author_id%22%3A%2263651907879%22%2C%22social_share_id%22%3A%224353673476443927_1796103102740%22%2C%22social_share_time%22%3A%221796103102%22%2C%22social_share_user_id%22%3A%224353673476443927%22%7D&share_extra_params=%7B%22schema_type%22%3A%221%22%7D",
                "https://www.iesdouyin.com/share/video/7704743295108648612/");
    }

    @Test public void xiaohongshu() {
        // notes and profiles keep only the token that lets them open in a browser
        cleans("https://www.xiaohongshu.com/discovery/item/6553f0a1000000001b00abcd?app_platform=android&ignoreEngage=true&app_version=8.15.0&share_from_user_hidden=true&xsec_source=app_share&type=normal&xsec_token=CBabcdefg=&author_share=1&xhsshare=CopyLink&shareRedId=ODk3NjQ1&apptime=1700000000&share_id=0123456789abcdef&share_channel=copy_link&wechatWid=abc",
                "https://www.xiaohongshu.com/discovery/item/6553f0a1000000001b00abcd?xsec_source=app_share&xsec_token=CBabcdefg=");
        keeps("https://www.xiaohongshu.com/explore/6553f0a1000000001b00abcd?xsec_token=ABc123&xsec_source=pc_feed");
        cleans("https://www.xiaohongshu.com/user/profile/5a1b2c3d4e5f?xsec_token=AB&xsec_source=app_share&xhsshare=CopyLink&appuid=123",
                "https://www.xiaohongshu.com/user/profile/5a1b2c3d4e5f?xsec_token=AB&xsec_source=app_share");
        keeps("https://www.xiaohongshu.com/search_result?keyword=%E7%8C%AB&source=web_explore_feed");
    }

    @Test public void zhihu() {
        cleans("https://www.zhihu.com/question/12345678/answer/87654321?utm_psn=1700000000000000000&utm_source=wechat_session&utm_medium=social&utm_oi=12345678",
                "https://www.zhihu.com/question/12345678/answer/87654321");
        cleans("https://zhuanlan.zhihu.com/p/123456789?utm_campaign=shareopn&utm_medium=social&utm_psn=1700000000000000001&utm_source=wechat_session",
                "https://zhuanlan.zhihu.com/p/123456789");
        cleans("https://www.zhihu.com/question/12345678/answer/87654321?share_code=AbCdEfGh&utm_psn=1", "https://www.zhihu.com/question/12345678/answer/87654321");
        keeps("https://www.zhihu.com/search?q=%E7%8C%AB&type=content");
    }

    @Test public void neteaseMusicKeepsOnlyTheId() {
        // the shape 163cn.tv redirects a shared song to; uct2 / userid identify the sharer
        cleans("https://y.music.163.com/m/song?id=1234567&uct2=U2FsdGVkX1abc&dlt=0846&app_version=9.1.65&sc=wmv&tn=",
                "https://y.music.163.com/m/song?id=1234567");
        cleans("https://music.163.com/playlist?id=123456&userid=987654", "https://music.163.com/playlist?id=123456");
        assertTrue(LinkCleaner.isShortLink("https://163cn.tv/AbCdEf"));
        keeps("https://music.163.com/search?keywords=abc");
    }

    @Test public void wechatArticlesLoseSessionAndShareFields() {
        // key / uin / pass_ticket belong to the sharer's WeChat session; __biz, mid, idx and sn pick the article
        cleans("https://mp.weixin.qq.com/s?__biz=MzA5NTI3OA==&mid=2650000001&idx=1&sn=0123abcd&chksm=8b1234&scene=21&key=deadbeef&ascene=1&uin=MTIzNDU2&devicetype=android-34&version=28003030&lang=zh_CN&nettype=WIFI&abtest_cookie=AAA&exportkey=n_ChQ&pass_ticket=abcd&wx_header=3&sessionid=1700000000&clicktime=1700000000&enterid=1700000000&sharer_shareinfo=abc&sharer_shareinfo_first=abc#wechat_redirect",
                "https://mp.weixin.qq.com/s?__biz=MzA5NTI3OA==&mid=2650000001&idx=1&sn=0123abcd#wechat_redirect");
        cleans("https://mp.weixin.qq.com/s/AbCdEfGhIjKlMnOp?scene=1&from=singlemessage&isappinstalled=0", "https://mp.weixin.qq.com/s/AbCdEfGhIjKlMnOp");
        // a search-engine temporary link needs every one of its fields
        keeps("https://mp.weixin.qq.com/s?src=11&timestamp=1700000000&ver=4870&signature=abcdef&new=1");
    }

    @Test public void internationalContentPagesKeepOnlyWhatPicksTheContent() {
        cleans("https://www.youtube.com/shorts/AbCdEfGhIjK?si=x&feature=share&new_tracker=1", "https://www.youtube.com/shorts/AbCdEfGhIjK");
        cleans("https://www.youtube.com/watch?v=dQw4w9WgXcQ&ab_channel=Someone&t=42", "https://www.youtube.com/watch?v=dQw4w9WgXcQ&t=42");
        cleans("https://youtu.be/dQw4w9WgXcQ?si=x&new_tracker=1", "https://youtu.be/dQw4w9WgXcQ");
        keeps("https://www.youtube.com/results?search_query=cat");
        keeps("https://www.youtube.com/watch_videos?video_ids=a,b,c");
        cleans("https://x.com/someone/status/1723456789012345678?s=46&t=AbCd&new_tracker=1", "https://x.com/someone/status/1723456789012345678");
        keeps("https://x.com/search?q=cat&src=typed_query");
        cleans("https://www.instagram.com/reel/C0abcdEFghi/?igsh=x&utm_source=ig_web&new_tracker=1", "https://www.instagram.com/reel/C0abcdEFghi/");
        cleans("https://www.instagram.com/p/C0abcdEFghi/?img_index=2&igsh=x", "https://www.instagram.com/p/C0abcdEFghi/?img_index=2");
        cleans("https://www.threads.net/@someone/post/C0abcdEFghi?xmt=AQGz&slof=1", "https://www.threads.net/@someone/post/C0abcdEFghi");
        cleans("https://open.spotify.com/track/4uLU6hMCjMI75M1A2tKUQC?si=abc&pi=xyz&nd=1", "https://open.spotify.com/track/4uLU6hMCjMI75M1A2tKUQC");
        cleans("https://www.reddit.com/r/cats/comments/abc123/title/?share_id=AbCdEf&utm_medium=android_app&utm_source=share&rdt=12345",
                "https://www.reddit.com/r/cats/comments/abc123/title/");
        cleans("https://www.facebook.com/share/p/AbCdEf/?mibextid=WC7FNe", "https://www.facebook.com/share/p/AbCdEf/");
    }

    @Test public void douyin() {
        // the main Douyin pages keep only the parameters that pick what is shown, everything else goes
        cleans("https://www.iesdouyin.com/share/video/7301234567890123456/?region=CN&mid=7301234567890000000&u_code=abc123&did=MS4wLjABAAAA&iid=MS4wLjABAAAB&with_sec_did=1&video_share_track_ver=&titleType=title&share_sign=xyz&share_version=270400&ts=1700000000&from_aid=6383&from_ssr=1&share_track_info=%7B%22link_description_type%22%3A%22%22%7D",
                "https://www.iesdouyin.com/share/video/7301234567890123456/");
        // the shape v.douyin.com redirects a shared profile to (ids made up)
        cleans("https://www.iesdouyin.com/share/user/MS4wLjABAAAAtarget?did=MS4wLjABAAAAdevice&iid=MS4wLjABAAAAinstall&with_sec_did=1&sec_uid=MS4wLjABAAAAtarget&from_ssr=1&from_aid=6383&from=web_code_link",
                "https://www.iesdouyin.com/share/user/MS4wLjABAAAAtarget?sec_uid=MS4wLjABAAAAtarget");
        cleans("https://www.douyin.com/video/7301234567890123456?previous_page=app_code_link", "https://www.douyin.com/video/7301234567890123456");
        cleans("https://m.douyin.com/share/video/7301234567890123456/?app=aweme&utm_source=copy&utm_campaign=client_share&utm_medium=android",
                "https://m.douyin.com/share/video/7301234567890123456/");
        keeps("https://www.douyin.com/jingxuan?modal_id=7301234567890123456");
        keeps("https://www.douyin.com/search/%E7%8C%AB?type=video");
        keeps("https://www.douyin.com/user/MS4wLjABAAAAtarget?vid=7301234567890123456&showTab=like");
    }

    @Test public void douyinOtherHostsOnlyLoseKnownTrackers() {
        // developer and live pages carry real parameters (sign-in requests, room settings): only known trackers go
        keeps("https://open.douyin.com/platform/oauth/connect?client_key=abc&response_type=code&scope=user_info&redirect_uri=https%3A%2F%2Fexample.com%2Fcb&state=1");
        cleans("https://live.douyin.com/123456789?share_track_info=x&previous_page=app_code_link&enter_from_merge=web_share_link",
                "https://live.douyin.com/123456789?enter_from_merge=web_share_link");
        keeps("https://api.iesdouyin.com/aweme/v1/feed/?did=1&iid=2");
    }

    @Test public void youtube() {
        cleans("https://youtu.be/dQw4w9WgXcQ?si=AbCdEfGhIjKlMnOp&t=42", "https://youtu.be/dQw4w9WgXcQ?t=42");
        cleans("https://www.youtube.com/watch?v=dQw4w9WgXcQ&list=PL123&index=3&pp=ygUEdGVzdA%3D%3D&feature=shared",
                "https://www.youtube.com/watch?v=dQw4w9WgXcQ&list=PL123&index=3");
    }

    @Test public void xAndTwitter() {
        cleans("https://x.com/someone/status/1723456789012345678?s=20&t=AbCdEfGh", "https://x.com/someone/status/1723456789012345678");
        cleans("https://twitter.com/someone/status/1723456789012345678?ref_src=twsrc%5Etfw", "https://twitter.com/someone/status/1723456789012345678");
    }

    @Test public void instagram() {
        cleans("https://www.instagram.com/reel/C0abcdEFghi/?igsh=MWQ1ZGUxMzBkMA==", "https://www.instagram.com/reel/C0abcdEFghi/");
        cleans("https://www.instagram.com/p/C0abcdEFghi/?utm_source=ig_web_copy_link&igshid=MzRlODBiNWFlZA==", "https://www.instagram.com/p/C0abcdEFghi/");
    }

    @Test public void tiktok() {
        cleans("https://www.tiktok.com/@someone/video/7301234567890123456?_r=1&_t=8hXyZ&is_from_webapp=1&sender_device=pc&share_app_id=1233&share_link_id=abcd&tt_from=copy&u_code=xyz&user_id=123&sec_user_id=MS4w&timestamp=1700000000&checksum=abc&is_copy_url=1&social_share_type=0",
                "https://www.tiktok.com/@someone/video/7301234567890123456");
        cleans("https://www.tiktok.com/@someone/video/7301234567890123456?lang=en&_t=8hXyZ&new_tracker=1", "https://www.tiktok.com/@someone/video/7301234567890123456");
        keeps("https://www.tiktok.com/search?q=cat");
    }

    @Test public void spotify() {
        cleans("https://open.spotify.com/track/4uLU6hMCjMI75M1A2tKUQC?si=0123456789abcdef", "https://open.spotify.com/track/4uLU6hMCjMI75M1A2tKUQC");
        cleans("https://open.spotify.com/playlist/37i9dQZF1DXcBWIGoYBM5M?si=abc&pt=xyz", "https://open.spotify.com/playlist/37i9dQZF1DXcBWIGoYBM5M?pt=xyz");
    }

    // ---- generic behaviour ----

    @Test public void genericParamsAndFragment() {
        cleans("https://example.com/page?id=5&utm_source=newsletter&fbclid=IwAR0abc#section-2", "https://example.com/page?id=5#section-2");
        cleans("https://example.com/?gclid=abc#top", "https://example.com/#top");
        cleans("https://EXAMPLE.com/?UTM_Source=x&Keep=1", "https://EXAMPLE.com/?Keep=1");
    }

    @Test public void unchangedLinksAreTheSameInstance() {
        keeps("https://example.com/search?q=telegram&page=2");
        keeps("https://example.com/plain/path");
        keeps("https://example.com/page#a?utm_source=x");
        keeps("ftp://example.com/?utm_source=x");
        keeps("mailto:someone@example.com");
    }

    @Test public void perSiteRulesDoNotLeak() {
        // "t" is tracking on x.com but a timestamp on YouTube; "si" only goes on its own sites.
        keeps("https://example.com/a?t=5&si=1");
    }

    // ---- finding links in text ----

    @Test public void findsLinksInChineseShareText() {
        String a = "【测试视频】 https://b23.tv/AbCdEf3，快来看！";
        List<LinkCleaner.Span> spans = LinkCleaner.findUrls(a);
        assertEquals(1, spans.size());
        assertEquals("https://b23.tv/AbCdEf3", spans.get(0).url);
        assertEquals(spans.get(0).url, a.substring(spans.get(0).start, spans.get(0).end));

        String b = "复制这条信息http://xhslink.com/a/AbCdEfGhIjK，打开【小红书】App查看精彩内容！";
        assertEquals("http://xhslink.com/a/AbCdEfGhIjK", LinkCleaner.findUrls(b).get(0).url);
    }

    @Test public void trimsTrailingPunctuation() {
        assertEquals("https://example.com/a?b=1", LinkCleaner.findUrls("See https://example.com/a?b=1.").get(0).url);
        assertEquals("https://example.com/wiki/Foo_(bar)", LinkCleaner.findUrls("(https://example.com/wiki/Foo_(bar))").get(0).url);
        assertEquals("https://example.com/x", LinkCleaner.findUrls("(see https://example.com/x)").get(0).url);
        assertEquals(2, LinkCleaner.findUrls("两个链接 https://a.com/1 和 https://b.com/2?x=1").size());
        assertEquals(0, LinkCleaner.findUrls("http:// 和 http://.").size());
    }

    @Test public void findsShortLinks() {
        List<LinkCleaner.Span> spans = LinkCleaner.findShortLinks("a https://b23.tv/x and https://www.bilibili.com/video/BV1 and http://xhslink.com/a/y");
        assertEquals(2, spans.size());
        assertEquals("https://b23.tv/x", spans.get(0).url);
        assertEquals("http://xhslink.com/a/y", spans.get(1).url);
        assertTrue(LinkCleaner.isShortLink("https://V.DOUYIN.com/abc/"));
        assertTrue(LinkCleaner.isShortLink("https://vm.tiktok.com/ZMabc/"));
        assertFalse(LinkCleaner.isShortLink("https://www.douyin.com/video/1"));
    }

    // ---- cleaning text with entities ----

    @Test public void shiftsEntitiesAroundACleanedLink() {
        String text = "A https://youtu.be/abc?si=XYZ B";
        TLRPC.MessageEntity before = new TLRPC.TL_messageEntityItalic();
        before.offset = 0;
        before.length = 1;
        TLRPC.MessageEntity after = new TLRPC.TL_messageEntityBold();
        after.offset = text.indexOf("B");
        after.length = 1;
        TLRPC.MessageEntity around = new TLRPC.TL_messageEntityUnderline();
        around.offset = 0;
        around.length = text.length();
        LinkCleaner.Result r = LinkCleaner.cleanText(text, new ArrayList<>(Arrays.asList(before, after, around)));
        assertTrue(r.changed);
        assertEquals("A https://youtu.be/abc B", r.text);
        assertEquals(0, before.offset);
        assertEquals(1, before.length);
        assertEquals(r.text.indexOf("B"), after.offset);
        assertEquals(1, after.length);
        assertEquals(0, around.offset);
        assertEquals(r.text.length(), around.length);
    }

    @Test public void twoLinksAndEmoji() {
        String text = "😀 https://x.com/a/status/1?s=20 b https://youtu.be/v?si=2 c";
        TLRPC.MessageEntity b = new TLRPC.TL_messageEntityBold();
        b.offset = text.indexOf(" b ") + 1;
        b.length = 1;
        TLRPC.MessageEntity c = new TLRPC.TL_messageEntityBold();
        c.offset = text.length() - 1;
        c.length = 1;
        LinkCleaner.Result r = LinkCleaner.cleanText(text, new ArrayList<>(Arrays.asList(b, c)));
        assertEquals("😀 https://x.com/a/status/1 b https://youtu.be/v c", r.text);
        assertEquals("b", r.text.substring(b.offset, b.offset + b.length));
        assertEquals("c", r.text.substring(c.offset, c.offset + c.length));
    }

    @Test public void leavesLinksInsideCodeAlone() {
        String text = "run https://example.com/?utm_source=x now";
        TLRPC.MessageEntity code = new TLRPC.TL_messageEntityCode();
        code.offset = text.indexOf("https");
        code.length = "https://example.com/?utm_source=x".length();
        LinkCleaner.Result r = LinkCleaner.cleanText(text, new ArrayList<>(Arrays.asList(code)));
        assertFalse(r.changed);
        assertSame(text, r.text);

        TLRPC.MessageEntity pre = new TLRPC.TL_messageEntityPre();
        pre.offset = 0;
        pre.length = text.length();
        assertFalse(LinkCleaner.cleanText(text, new ArrayList<>(Arrays.asList(pre))).changed);
    }

    @Test public void cleansTextUrlEntities() {
        TLRPC.MessageEntity link = new TLRPC.TL_messageEntityTextUrl();
        link.offset = 0;
        link.length = 10;
        link.url = "https://example.com/?fbclid=1";
        LinkCleaner.Result r = LinkCleaner.cleanText("click here", new ArrayList<>(Arrays.asList(link)));
        assertTrue(r.changed);
        assertEquals("click here", r.text);
        assertEquals("https://example.com/", link.url);
        assertEquals(0, link.offset);
        assertEquals(10, link.length);
    }

    @Test public void partialOverlapStaysInBounds() {
        String text = "go https://x.com/a?s=20&t=1 end";
        TLRPC.MessageEntity odd = new TLRPC.TL_messageEntityBold();
        odd.offset = text.indexOf("x.com");
        odd.length = text.length() - odd.offset;
        LinkCleaner.Result r = LinkCleaner.cleanText(text, new ArrayList<>(Arrays.asList(odd)));
        assertEquals("go https://x.com/a end", r.text);
        assertEquals(r.text.indexOf("https"), odd.offset);
        assertEquals(r.text.length(), odd.offset + odd.length);
    }

    @Test public void idempotentAndNoOps() {
        LinkCleaner.Result first = LinkCleaner.cleanText("x https://x.com/a?s=20", null);
        assertEquals("x https://x.com/a", first.text);
        assertFalse(LinkCleaner.cleanText(first.text, null).changed);
        String plain = "没有链接的消息";
        assertSame(plain, LinkCleaner.cleanText(plain, null).text);
        assertFalse(LinkCleaner.cleanText("", null).changed);
    }

    @Test public void leavesLinksThatRunIntoTextAlone() {
        // Telegram would keep "，这个好听" / "）" / "!好听" in the link: cleaning would glue it onto the video id or the path.
        String a = "https://youtu.be/dQw4w9WgXcQ?si=AbCd，这个好听";
        assertSame(a, LinkCleaner.cleanText(a, null).text);
        String b = "（详见 https://example.com/a?utm_source=x）";
        assertSame(b, LinkCleaner.cleanText(b, null).text);
        String c = "https://youtu.be/x?si=abc!好听";
        assertSame(c, LinkCleaner.cleanText(c, null).text);
        // A space, a line break or an ASCII quote ends the link for Telegram too: cleaned as usual.
        assertEquals("https://youtu.be/dQw4w9WgXcQ 这个好听", LinkCleaner.cleanText("https://youtu.be/dQw4w9WgXcQ?si=AbCd 这个好听", null).text);
        assertEquals("see https://x.com/a.\n下一行", LinkCleaner.cleanText("see https://x.com/a?s=20.\n下一行", null).text);
        assertEquals("\"https://x.com/a\"", LinkCleaner.cleanText("\"https://x.com/a?s=20\"", null).text);
        assertTrue(LinkCleaner.runsIntoText("http://xhslink.com/a/AbC，打开", "http://xhslink.com/a/AbC".length()));
        assertFalse(LinkCleaner.runsIntoText("http://xhslink.com/a/AbC", "http://xhslink.com/a/AbC".length()));
    }

    @Test public void entitiesTelegramAddsOnALink() {
        // getEntities() puts a messageEntityUrl on every link; a text link may cover the same words.
        String text = "看 https://x.com/a?s=20 吧";
        int start = text.indexOf("https");
        int len = "https://x.com/a?s=20".length();
        TLRPC.MessageEntity auto = new TLRPC.TL_messageEntityUrl();
        auto.offset = start;
        auto.length = len;
        TLRPC.MessageEntity link = new TLRPC.TL_messageEntityTextUrl();
        link.offset = start;
        link.length = len;
        link.url = "https://x.com/a?s=20";
        LinkCleaner.Result r = LinkCleaner.cleanText(text, new ArrayList<>(Arrays.asList(auto, link)));
        assertEquals("看 https://x.com/a 吧", r.text);
        assertEquals("https://x.com/a", r.text.substring(auto.offset, auto.offset + auto.length));
        assertEquals("https://x.com/a", r.text.substring(link.offset, link.offset + link.length));
        assertEquals("https://x.com/a", link.url);
    }

    @Test public void linksToPrepareFindsShortAndGluedLinks() {
        String text = "看 https://b23.tv/AbC 和 https://www.bilibili.com/video/BV1?vd_source=x，笑死 还有 https://example.com/plain，好 https://youtu.be/v?si=1 结束";
        List<LinkCleaner.Span> spans = LinkCleaner.linksToPrepare(text);
        assertEquals(2, spans.size());
        assertEquals("https://b23.tv/AbC", spans.get(0).url);                             // short link: expand
        assertEquals("https://www.bilibili.com/video/BV1?vd_source=x", spans.get(1).url); // cleanable and glued: add a space
        // "example.com/plain" is glued but has nothing to clean; "youtu.be/v?si=1" is followed by a space: no work for either.
    }

    @Test public void linksToPrepareLeavesMarkdownAlone() {
        // Inside `code`: getEntities turns it into a code entity, which is never changed.
        assertEquals(0, LinkCleaner.linksToPrepare("看 `https://b23.tv/AbC` 和 `https://x.com/a?s=20`，好").size());
        // Closing markdown markers are not part of a short code, and are not text the link runs into.
        String bold = "**https://b23.tv/AbC**";
        List<LinkCleaner.Span> spans = LinkCleaner.linksToPrepare(bold);
        assertEquals("https://b23.tv/AbC", spans.get(0).url);
        assertFalse(LinkCleaner.needsSpaceAfter(bold, spans.get(0).end));
        assertEquals(0, LinkCleaner.linksToPrepare("||https://x.com/a?s=20|| 剧透").size());
        assertTrue(LinkCleaner.needsSpaceAfter("https://b23.tv/AbC，打开", "https://b23.tv/AbC".length()));
        assertFalse(LinkCleaner.needsSpaceAfter("https://b23.tv/AbC", "https://b23.tv/AbC".length()));
    }
}
