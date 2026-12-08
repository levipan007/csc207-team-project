package view.theme;

import java.awt.Font;
import java.util.HashSet;
import java.util.Set;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ThemeTest {
    @Test
    void everyWeightUsesTheBundledHostGrotesk() {
        final Set<String> faces = new HashSet<>();
        for (Font font : new Font[] {Theme.regular(14), Theme.medium(14), Theme.semibold(14), Theme.bold(14)}) {
            assertTrue(font.getFamily().startsWith("Host Grotesk"), "bundled, not the machine's: " + font.getFamily());
            assertEquals(14f, font.getSize2D());
            faces.add(font.getFontName());
        }
        assertEquals(4, faces.size(), "each weight is its own face: " + faces);
        assertTrue(Theme.bold(22).canDisplayUpTo("Order #12 · 4:07 × 2 …") < 0, "symbols the screens use");
    }
}
