package view.theme;

import java.awt.Color;
import java.awt.Font;
import java.awt.FontFormatException;
import java.awt.GraphicsEnvironment;
import java.awt.font.TextAttribute;
import java.io.IOException;
import java.io.InputStream;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Design tokens from the Figma mid-fi ("Color" and "Radius" variable collections).
 * Every screen takes its colours, corner radii and fonts from here.
 */
public final class Theme {
    public static final Color BG_CANVAS = hex(0xF6F6F7);
    public static final Color BG_SURFACE = Color.WHITE;
    /** A white card under the pointer. */
    public static final Color BG_SURFACE_HOVER = hex(0xF1F1F3);
    public static final Color BG_SUBTLE = hex(0xF6F6F7);
    public static final Color BG_LANE = hex(0xECECEE);
    public static final Color BG_PLACEHOLDER = hex(0xDBDBDE);
    public static final Color BG_INVERSE = hex(0x1F1F21);
    public static final Color BG_ACCENT = hex(0xE86B1F);
    public static final Color BG_DANGER_SUBTLE = hex(0xFCE8E8);
    public static final Color BG_SUCCESS_SUBTLE = hex(0xE3F4E8);
    /** Selected rows and text. */
    public static final Color BG_ACCENT_SUBTLE = hex(0xFDEDE3);
    public static final Color BG_WARNING_SUBTLE = hex(0xFFF2CC);
    public static final Color TEXT_PRIMARY = hex(0x1F1F21);
    public static final Color TEXT_SECONDARY = hex(0x6B6E75);
    public static final Color TEXT_DISABLED = hex(0xB4B6BB);
    public static final Color TEXT_ON_FILL = Color.WHITE;
    public static final Color TEXT_ACCENT = hex(0xE86B1F);
    public static final Color TEXT_DANGER = hex(0xC72E2E);
    public static final Color TEXT_SUCCESS = hex(0x1D7A3A);
    public static final Color TEXT_WARNING = hex(0x8A5B00);
    public static final Color BORDER_DEFAULT = hex(0xDBDEE3);
    public static final Color BORDER_ACCENT = hex(0xE86B1F);

    public static final int RADIUS_SM = 12;
    public static final int RADIUS_LG = 20;
    /** Fully rounded ends, used by every button, chip and stepper. */
    public static final int RADIUS_FULL = 999;

    private static final List<String> FAMILIES = Arrays.asList(
            "Host Grotesk", "Inter", "Helvetica Neue", "Segoe UI", "SansSerif");
    private static final String FAMILY = pickFamily();
    /** Host Grotesk, bundled in resources/fonts, by weight; empty if the files can't be read. */
    private static final Map<Integer, Font> BUNDLED = loadBundled();

    private Theme() {
    }

    /** Figma weights: 400 regular, 500 medium, 600 semibold, 700 bold. */
    public static Font font(int weight, float size) {
        final Font bundled = BUNDLED.get(weight >= 700 ? 700 : weight >= 600 ? 600 : weight >= 500 ? 500 : 400);
        if (bundled != null) {
            return bundled.deriveFont(size);
        }
        final Map<TextAttribute, Object> attributes = new HashMap<>();
        attributes.put(TextAttribute.FAMILY, FAMILY);
        attributes.put(TextAttribute.SIZE, size);
        attributes.put(TextAttribute.WEIGHT, weightAttribute(weight));
        Font result = new Font(attributes);
        if (weight >= 600 && !result.isBold() && result.getFamily().equals(new Font(FAMILY, Font.PLAIN, 1)
                .getFamily())) {
            result = result.deriveFont(Font.BOLD);
        }
        return result;
    }

    public static Font regular(float size) { return font(400, size); }
    public static Font medium(float size) { return font(500, size); }
    public static Font semibold(float size) { return font(600, size); }
    public static Font bold(float size) { return font(700, size); }

    private static Float weightAttribute(int weight) {
        if (weight >= 700) {
            return TextAttribute.WEIGHT_BOLD;
        }
        if (weight >= 600) {
            return TextAttribute.WEIGHT_SEMIBOLD;
        }
        if (weight >= 500) {
            return TextAttribute.WEIGHT_MEDIUM;
        }
        return TextAttribute.WEIGHT_REGULAR;
    }

    /**
     * Loads one file per weight, so every machine shows the same font whether or not
     * it is installed. Each weight is its own file because Java can't pick weights
     * out of a variable font.
     */
    private static Map<Integer, Font> loadBundled() {
        final Map<Integer, Font> fonts = new HashMap<>();
        for (int weight : new int[] {400, 500, 600, 700}) {
            try (InputStream file = Theme.class.getResourceAsStream("/fonts/host-grotesk-" + weight + ".ttf")) {
                if (file == null) {
                    return new HashMap<>();
                }
                final Font font = Font.createFont(Font.TRUETYPE_FONT, file);
                registerQuietly(font);
                fonts.put(weight, font);
            }
            catch (IOException | FontFormatException exception) {
                return new HashMap<>();
            }
        }
        return fonts;
    }

    /** Also lets text that names the family (e.g. HTML labels) find it; optional. */
    private static void registerQuietly(Font font) {
        try {
            GraphicsEnvironment.getLocalGraphicsEnvironment().registerFont(font);
        }
        catch (RuntimeException ignored) {
            // Headless or restricted: the Font objects still work without registering.
        }
    }

    private static String pickFamily() {
        try {
            final List<String> installed = Arrays.asList(
                    GraphicsEnvironment.getLocalGraphicsEnvironment().getAvailableFontFamilyNames());
            for (String family : FAMILIES) {
                if (installed.contains(family)) {
                    return family;
                }
            }
        }
        catch (RuntimeException headless) {
            // Fall through to the logical font.
        }
        return "SansSerif";
    }

    private static Color hex(int rgb) {
        return new Color(rgb);
    }
}
