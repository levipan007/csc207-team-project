package view.menu_management;

import app.AppBuilder;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import javax.swing.JTabbedPane;
import javax.swing.JTable;
import javax.swing.SwingUtilities;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

class SavedMenuDetailsViewTest {
    @TempDir
    Path directory;

    @Test
    void opensLegacyAndCurrentItemsTogetherInTheMenuTable() throws Exception {
        try (InputStream fixture = getClass().getResourceAsStream("/menu/mixed-version-menu.json")) {
            assertNotNull(fixture);
            Files.copy(fixture, directory.resolve("menu.json"));
        }

        SwingUtilities.invokeAndWait(() -> {
            JTabbedPane app = new AppBuilder(directory, "truck-1").buildPanel();
            JTable table = (JTable) MenuViewTest.find(app, "menu.table");
            int name = table.getColumn("Item").getModelIndex();
            int category = table.getColumn("Category").getModelIndex();
            int prepTime = table.getColumn("Prep (min)").getModelIndex();
            table.getRowSorter().toggleSortOrder(name);

            assertEquals(2, table.getRowCount());
            assertEquals("Burger", table.getValueAt(0, name));
            assertEquals("Other", table.getValueAt(0, category));
            assertEquals(0, table.getValueAt(0, prepTime));
            assertEquals("Lemonade", table.getValueAt(1, name));
            assertEquals("Drinks", table.getValueAt(1, category));
            assertEquals(4, table.getValueAt(1, prepTime));
        });
    }
}
