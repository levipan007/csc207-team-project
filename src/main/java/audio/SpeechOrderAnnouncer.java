package audio;

import java.awt.Toolkit;
import java.io.IOException;
import java.lang.ProcessBuilder.Redirect;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.Executor;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import use_case.ordering.mark_ready.OrderAnnouncer;

/**
 * Says "Order twelve is ready for pickup" out loud, using the speech tool that comes
 * with the computer: "say" on macOS, the built-in speech synthesizer on Windows,
 * and espeak on Linux. If speaking does not work it beeps instead.
 *
 * <p>Following the OrderAnnouncer contract, announce() returns right away (the
 * speaking happens on a background thread, one order after another) and never throws.
 * Use it in place of NoOpOrderAnnouncer when wiring the mark ready use case.
 */
public final class SpeechOrderAnnouncer implements OrderAnnouncer {
    private static final long MAX_SECONDS = 15;

    private final String osName;
    private final CommandRunner runner;
    private final Executor executor;
    private final Runnable beep;

    public SpeechOrderAnnouncer() {
        this(System.getProperty("os.name", ""), SpeechOrderAnnouncer::runProcess, backgroundThread(),
                SpeechOrderAnnouncer::systemBeep);
    }

    /** Tests pass their own runner, executor and beep so nothing is actually spoken. */
    SpeechOrderAnnouncer(String osName, CommandRunner runner, Executor executor, Runnable beep) {
        this.osName = osName == null ? "" : osName;
        this.runner = runner;
        this.executor = executor;
        this.beep = beep;
    }

    @Override
    public void announce(int orderNumber) {
        if (orderNumber <= 0) {
            return;
        }
        try {
            List<String> command = commandFor(osName, message(orderNumber));
            executor.execute(() -> speak(command));
        }
        catch (RuntimeException exception) {
            // Marking an order ready must still work even if the announcement can't start.
        }
    }

    private void speak(List<String> command) {
        boolean spoken = false;
        try {
            spoken = !command.isEmpty() && runner.run(command);
        }
        catch (IOException | RuntimeException exception) {
            spoken = false;
        }
        catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
        }
        if (!spoken) {
            try {
                beep.run();
            }
            catch (RuntimeException exception) {
                // No sound at all is still better than crashing.
            }
        }
    }

    private static final String[] SMALL = {"zero", "one", "two", "three", "four", "five", "six", "seven",
        "eight", "nine", "ten", "eleven", "twelve", "thirteen", "fourteen", "fifteen", "sixteen",
        "seventeen", "eighteen", "nineteen"};
    private static final String[] TENS = {"", "", "twenty", "thirty", "forty", "fifty", "sixty", "seventy",
        "eighty", "ninety"};

    /** What is said for an order. */
    static String message(int orderNumber) {
        return "Order " + inWords(orderNumber) + " is ready for pickup";
    }

    /**
     * Writes the number in English words, e.g. 12 becomes "twelve". Some voices read
     * "12" digit by digit ("one two"), so we never give them the digits.
     */
    static String inWords(int number) {
        if (number < 0 || number >= 1_000_000) {
            return Integer.toString(number);
        }
        if (number < 20) {
            return SMALL[number];
        }
        if (number < 100) {
            String words = TENS[number / 10];
            if (number % 10 != 0) {
                words += "-" + SMALL[number % 10];
            }
            return words;
        }
        if (number < 1000) {
            String words = SMALL[number / 100] + " hundred";
            if (number % 100 != 0) {
                words += " " + inWords(number % 100);
            }
            return words;
        }
        String words = inWords(number / 1000) + " thousand";
        if (number % 1000 != 0) {
            words += " " + inWords(number % 1000);
        }
        return words;
    }

    /**
     * The command that speaks the text on this operating system, or an empty list if
     * we don't know one. The text only ever contains an order number, so it is safe to
     * put inside the command.
     */
    static List<String> commandFor(String osName, String text) {
        String os = osName.toLowerCase(Locale.ROOT);
        if (os.contains("mac")) {
            return List.of("say", text);
        }
        if (os.contains("win")) {
            return List.of("powershell", "-NoProfile", "-Command",
                    "Add-Type -AssemblyName System.Speech; "
                            + "(New-Object System.Speech.Synthesis.SpeechSynthesizer).Speak('" + text + "')");
        }
        if (os.contains("linux")) {
            return List.of("espeak", text);
        }
        return Collections.emptyList();
    }

    /** Runs a command and tells whether it finished successfully. */
    interface CommandRunner {
        boolean run(List<String> command) throws IOException, InterruptedException;
    }

    private static boolean runProcess(List<String> command) throws IOException, InterruptedException {
        Process process = new ProcessBuilder(command).redirectErrorStream(true)
                .redirectOutput(Redirect.DISCARD).start();
        if (!process.waitFor(MAX_SECONDS, TimeUnit.SECONDS)) {
            process.destroy();
            return false;
        }
        return process.exitValue() == 0;
    }

    private static void systemBeep() {
        Toolkit.getDefaultToolkit().beep();
    }

    /** One background thread, so announcements play in order and never block the screen. */
    private static ExecutorService backgroundThread() {
        return Executors.newSingleThreadExecutor(task -> {
            Thread thread = new Thread(task, "order-announcer");
            thread.setDaemon(true);
            return thread;
        });
    }

    /** Try it: run this class in IntelliJ and you should hear "Order twelve is ready for pickup". */
    public static void main(String[] args) throws InterruptedException {
        new SpeechOrderAnnouncer().announce(12);
        // Wait for the background thread, since it does not keep the program running.
        Thread.sleep(5000);
    }
}
