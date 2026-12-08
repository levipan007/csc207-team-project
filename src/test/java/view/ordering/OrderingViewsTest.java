package view.ordering;

import java.awt.Component;
import java.awt.Container;
import java.awt.image.BufferedImage;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import javax.imageio.ImageIO;
import javax.swing.JLabel;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class OrderingViewsTest {
    @Test
    void itemLinesSplitQuantityNameAndNote() {
        assertEquals(Arrays.asList("2", "Burger", "No onions"), texts(OrderLine.fromItemLine("2 × Burger (No onions)")));
        assertEquals(Arrays.asList("1", "Tacos (3)"), texts(OrderLine.fromItemLine("1 × Tacos (3)")));
        assertEquals(Arrays.asList("1", "Mystery"), texts(OrderLine.fromItemLine("Mystery")));
    }

    @Test
    void ticketTimersReadAsMinutesAndSecondsThenHours() {
        assertEquals("0:00", CookingBoardView.clockText(0));
        assertEquals("4:07", CookingBoardView.clockText(247));
        assertEquals("59:59", CookingBoardView.clockText(3599));
        assertEquals("1:02:03", CookingBoardView.clockText(3723));
    }

    @Test
    void menuPicturesLoadOnceAsSmallCopiesAndBadFilesKeepThePlaceholder(@TempDir Path directory) throws Exception {
        final Path file = directory.resolve("burger.png");
        ImageIO.write(new BufferedImage(1600, 900, BufferedImage.TYPE_INT_RGB), "png", file.toFile());
        final List<Runnable> loads = new ArrayList<>();
        final AtomicInteger repaints = new AtomicInteger();
        final MenuImages images = new MenuImages(repaints::incrementAndGet, loads::add, Runnable::run);

        assertNull(images.get(file.toString()), "nothing is read on the Swing thread");
        assertNull(images.get(file.toString()));
        assertEquals(1, loads.size(), "each file is only read once");
        loads.remove(0).run();

        final BufferedImage loaded = images.get(file.toString());
        assertNotNull(loaded);
        assertEquals(1, repaints.get(), "the grid repaints once the picture is ready");
        assertTrue(loaded.getWidth() <= 400 && loaded.getHeight() >= 208, "a small copy that still covers the card");

        assertNull(images.get(""));
        assertNull(images.get(directory.resolve("missing.png").toString()));
        loads.remove(0).run();
        assertNull(images.get(directory.resolve("missing.png").toString()));
        assertEquals(1, repaints.get());
    }

    private static java.util.List<String> texts(Container root) {
        final java.util.List<String> result = new java.util.ArrayList<>();
        for (Component component : root.getComponents()) {
            if (component instanceof JLabel) {
                result.add(((JLabel) component).getText());
            }
            else if (component instanceof Container) {
                result.addAll(texts((Container) component));
            }
        }
        return result;
    }
}
