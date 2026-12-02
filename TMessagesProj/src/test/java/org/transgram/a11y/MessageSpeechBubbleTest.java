package org.transgram.a11y;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import java.util.TimeZone;

import org.junit.Test;

public class MessageSpeechBubbleTest {
    private static final TimeZone TZ = TimeZone.getTimeZone("Asia/Shanghai");
    private static final SpeechFormat ZH = new SpeechFormatZh();
    private static final SpeechSettings BRIEF = SpeechSettings.forPreset(SpeechPreset.BRIEF);
    private static final SpeechSettings STD = SpeechSettings.forPreset(SpeechPreset.STANDARD);

    private static String say(SpeechInput in, SpeechSettings s) {
        return MessageSpeech.join(MessageSpeech.build(in, s, ZH, 0, TZ), ZH);
    }

    @Test public void pollAddsTypeAndState() {
        SpeechInput in = new SpeechInput();
        in.kind = SpeechInput.Kind.POLL;
        in.pollQuestion = "去哪吃";
        in.poll = new BubbleElementSpeech.PollInfo();
        in.poll.multiple = true;
        in.poll.anonymous = true;
        assertTrue(say(in, STD), say(in, STD).contains("投票 去哪吃，多选，匿名"));
        assertTrue(say(in, BRIEF), say(in, BRIEF).contains("投票 去哪吃，多选"));
        assertFalse(say(in, BRIEF), say(in, BRIEF).contains("匿名"));
    }

    @Test public void pollWithoutExtraInfoIsUnchanged() {
        SpeechInput in = new SpeechInput();
        in.kind = SpeechInput.Kind.POLL;
        in.pollQuestion = "去哪吃";
        assertTrue(say(in, STD), say(in, STD).startsWith("投票 去哪吃"));
        assertFalse(say(in, STD), say(in, STD).startsWith("投票 去哪吃，"));
        in.poll = new BubbleElementSpeech.PollInfo(); // single choice, public, open: nothing to add
        assertFalse(say(in, STD), say(in, STD).startsWith("投票 去哪吃，"));
    }

    @Test public void todoSaysTitleAndProgress() {
        SpeechInput in = new SpeechInput();
        in.kind = SpeechInput.Kind.TODO;
        in.todoTitle = "周末";
        in.todoDone = 2;
        in.todoTotal = 5;
        assertTrue(say(in, STD), say(in, STD).contains("待办清单 周末，已完成 2 项，共 5 项"));
        assertTrue(say(in, BRIEF), say(in, BRIEF).contains("待办清单 周末"));
        assertFalse(say(in, BRIEF), say(in, BRIEF).contains("已完成"));
    }
}
