package audio;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SpeechOrderAnnouncerTest {
    private final List<List<String>> commands = new ArrayList<>();
    private int beeps;

    @Test
    void macSaysTheOrderNumber() {
        announcer("Mac OS X", command -> {
            commands.add(command);
            return true;
        }).announce(12);

        assertEquals(List.of(List.of("say", "Order twelve is ready for pickup")), commands);
        assertEquals(0, beeps);
    }

    @Test
    void saysTheNumberInWords() {
        assertEquals("seven", SpeechOrderAnnouncer.inWords(7));
        assertEquals("twelve", SpeechOrderAnnouncer.inWords(12));
        assertEquals("forty", SpeechOrderAnnouncer.inWords(40));
        assertEquals("forty-two", SpeechOrderAnnouncer.inWords(42));
        assertEquals("one hundred", SpeechOrderAnnouncer.inWords(100));
        assertEquals("one hundred five", SpeechOrderAnnouncer.inWords(105));
        assertEquals("three hundred twenty-one", SpeechOrderAnnouncer.inWords(321));
        assertEquals("two thousand twenty-six", SpeechOrderAnnouncer.inWords(2026));
        assertEquals("1000000", SpeechOrderAnnouncer.inWords(1_000_000));
    }

    @Test
    void picksACommandForEachSystem() {
        assertEquals("powershell", SpeechOrderAnnouncer.commandFor("Windows 11", "hi").get(0));
        assertTrue(SpeechOrderAnnouncer.commandFor("Windows 11", "Order 3 is ready for pickup").get(3)
                .contains("Speak('Order 3 is ready for pickup')"));
        assertEquals(List.of("espeak", "hi"), SpeechOrderAnnouncer.commandFor("Linux", "hi"));
        assertTrue(SpeechOrderAnnouncer.commandFor("Plan 9", "hi").isEmpty());
    }

    @Test
    void beepsWhenSpeakingFailsAndNeverThrows() {
        announcer("Mac OS X", command -> false).announce(1);
        announcer("Linux", command -> {
            throw new IOException("espeak is not installed");
        }).announce(2);
        announcer("Plan 9", command -> true).announce(3);
        assertEquals(3, beeps);

        SpeechOrderAnnouncer broken = new SpeechOrderAnnouncer("Mac OS X", command -> {
            throw new IllegalStateException("boom");
        }, Runnable::run, () -> {
            throw new IllegalStateException("no speaker");
        });
        broken.announce(4);
        new SpeechOrderAnnouncer("Mac OS X", command -> true, task -> {
            throw new IllegalStateException("thread pool is shut down");
        }, () -> beeps++).announce(5);
    }

    @Test
    void ignoresOrderNumbersBelowOne() {
        announcer("Mac OS X", command -> {
            commands.add(command);
            return true;
        }).announce(0);
        assertTrue(commands.isEmpty());
        assertEquals(0, beeps);
    }

    @Test
    void doesNotWaitForTheSpeechToFinish() {
        List<Runnable> queued = new ArrayList<>();
        new SpeechOrderAnnouncer("Mac OS X", command -> {
            commands.add(command);
            return true;
        }, queued::add, () -> beeps++).announce(7);

        assertTrue(commands.isEmpty());
        queued.get(0).run();
        assertEquals(1, commands.size());
    }

    /** Runs the speaking right away (no background thread) so the test can check it. */
    private SpeechOrderAnnouncer announcer(String osName, SpeechOrderAnnouncer.CommandRunner runner) {
        return new SpeechOrderAnnouncer(osName, runner, Runnable::run, () -> beeps++);
    }
}
