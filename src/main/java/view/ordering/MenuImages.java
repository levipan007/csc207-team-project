package view.ordering;

import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Executor;
import java.util.concurrent.Executors;
import javax.imageio.ImageIO;
import javax.swing.SwingUtilities;

/**
 * Menu item pictures for the order grid. Each file is read once, off the Swing
 * thread, and kept as a small copy, so scrolling and re-rendering the grid never
 * touches the disk. A missing, unreadable or very large file just keeps the
 * placeholder.
 */
final class MenuImages {
    /** Same limit as the menu screen's preview. */
    private static final long MAX_BYTES = 10_000_000;
    /** Twice the card size, so pictures stay sharp on a Retina screen. */
    private static final int WIDTH = 320;
    private static final int HEIGHT = 208;

    private final Map<String, BufferedImage> loaded = new ConcurrentHashMap<>();
    private final Set<String> requested = ConcurrentHashMap.newKeySet();
    private final Executor loader;
    private final Executor screen;
    private final Runnable onLoaded;

    MenuImages(Runnable onLoaded) {
        this(onLoaded, Executors.newSingleThreadExecutor(task -> {
            final Thread thread = new Thread(task, "menu-images");
            thread.setDaemon(true);
            return thread;
        }), SwingUtilities::invokeLater);
    }

    MenuImages(Runnable onLoaded, Executor loader, Executor screen) {
        this.onLoaded = Objects.requireNonNull(onLoaded);
        this.loader = Objects.requireNonNull(loader);
        this.screen = Objects.requireNonNull(screen);
    }

    /** The picture if it has loaded, otherwise null (and starts loading it). */
    BufferedImage get(String reference) {
        if (reference == null || reference.isBlank()) {
            return null;
        }
        final BufferedImage image = loaded.get(reference);
        if (image == null && requested.add(reference)) {
            loader.execute(() -> load(reference));
        }
        return image;
    }

    private void load(String reference) {
        try {
            final File file = new File(reference);
            if (!file.isFile() || file.length() > MAX_BYTES) {
                return;
            }
            final BufferedImage source = ImageIO.read(file);
            if (source == null) {
                return;
            }
            loaded.put(reference, shrink(source));
            screen.execute(onLoaded);
        }
        catch (IOException | SecurityException exception) {
            // Keep the placeholder; the menu screen reports bad files when they are chosen.
        }
    }

    /** Scales the picture down to cover the card's image area, keeping its proportions. */
    static BufferedImage shrink(BufferedImage source) {
        final double scale = Math.min(1.0, Math.max((double) WIDTH / source.getWidth(),
                (double) HEIGHT / source.getHeight()));
        final int width = Math.max(1, (int) Math.round(source.getWidth() * scale));
        final int height = Math.max(1, (int) Math.round(source.getHeight() * scale));
        final BufferedImage result = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB);
        final Graphics2D g = result.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        g.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
        g.drawImage(source, 0, 0, width, height, null);
        g.dispose();
        return result;
    }
}
