package app;

import data_access.JsonMenuDataAccessObject;
import data_access.MenuDataAccess;
import entity.MenuItem;
import interface_adapter.session.CurrentSession;
import java.awt.Component;
import java.awt.Container;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import javax.imageio.ImageIO;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JTabbedPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import use_case.shared.DataAccessException;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Exercises real screen actions through the assembled CA engines and JSON adapters. */
class AppBuilderIntegrationTest {
    @TempDir
    Path directory;

    @Test
    void addedItemKeepsItsCategoryAndPrepTimeAfterReopening() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            JTabbedPane app = new AppBuilder(directory, "truck-1").buildPanel();
            find(app, "menu.name", JTextField.class).setText("Chicken Taco");
            find(app, "menu.price", JTextField.class).setText("5.00");
            find(app, "menu.category", JTextField.class).setText("Tacos");
            find(app, "menu.prepTime", JTextField.class).setText("5");
            find(app, "menu.save", JButton.class).doClick();

            JTabbedPane reopened = new AppBuilder(directory, "truck-1").buildPanel();
            JTable table = find(reopened, "menu.table", JTable.class);
            assertEquals(1, table.getRowCount());
            assertEquals("Chicken Taco", table.getValueAt(0, 0));
            table.setRowSelectionInterval(0, 0);
            find(reopened, "menu.edit", JButton.class).doClick();
            assertEquals("Tacos", find(reopened, "menu.category", JTextField.class).getText());
            assertEquals("5", find(reopened, "menu.prepTime", JTextField.class).getText());
        });
    }

    @Test
    void correctingInvalidPrepTimeOnTheAddFormSavesOneItem() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            final JTabbedPane app = new AppBuilder(directory, "truck-1").buildPanel();
            final JTextField name = find(app, "menu.name", JTextField.class);
            final JTextField price = find(app, "menu.price", JTextField.class);
            final JTextField category = find(app, "menu.category", JTextField.class);
            final JTextField prepTime = find(app, "menu.prepTime", JTextField.class);
            final JButton add = find(app, "menu.save", JButton.class);
            final JTable table = find(app, "menu.table", JTable.class);

            name.setText("Chicken Taco");
            price.setText("5.00");
            category.setText("Tacos");
            prepTime.setText("-1");
            add.doClick();

            assertEquals(0, table.getRowCount());
            assertTrue(find(app, "menu.message", JTextArea.class).getText().contains("Prep time"));
            assertEquals("Chicken Taco", name.getText());
            assertEquals("5.00", price.getText());
            assertEquals("Tacos", category.getText());
            assertEquals("-1", prepTime.getText());

            prepTime.setText("5");
            add.doClick();
            assertEquals(1, table.getRowCount());
            assertEquals("Chicken Taco", table.getValueAt(0, 0));
        });

        final List<MenuItem> saved = new JsonMenuDataAccessObject(directory).getAllForTruck("truck-1");
        assertEquals(1, saved.size());
        final MenuItem taco = saved.get(0);
        assertEquals("Chicken Taco", taco.getName());
        assertEquals(500L, taco.getPriceCents());
        assertEquals("Tacos", taco.getCategory());
        assertEquals(5, taco.getPrepTimeMinutes());
    }

    @Test
    void invalidPrepTimeKeepsTheEditOpenAndProtectsSavedDetails() throws Exception {
        JsonMenuDataAccessObject storage = new JsonMenuDataAccessObject(directory);
        storage.createIfAbsent(new MenuItem("taco", "truck-1", "Chicken Taco", "", 500, "", true, false,
                "Tacos", 5));

        SwingUtilities.invokeAndWait(() -> {
            JTabbedPane app = new AppBuilder(directory, "truck-1").buildPanel();
            find(app, "menu.table", JTable.class).setRowSelectionInterval(0, 0);
            find(app, "menu.edit", JButton.class).doClick();
            JTextField category = find(app, "menu.category", JTextField.class);
            JTextField prepTime = find(app, "menu.prepTime", JTextField.class);
            category.setText("Specials");
            prepTime.setText("-1");
            find(app, "menu.save", JButton.class).doClick();

            assertEquals("Prep time must be 0 minutes or more.", find(app, "menu.message", JTextArea.class).getText());
            assertEquals("Specials", category.getText());
            assertEquals("-1", prepTime.getText());
            MenuItem stored = storage.get("taco");
            assertEquals("Tacos", stored.getCategory());
            assertEquals(5, stored.getPrepTimeMinutes());

            prepTime.setText("7");
            find(app, "menu.save", JButton.class).doClick();
        });

        MenuItem reloaded = new JsonMenuDataAccessObject(directory).get("taco");
        assertEquals("Specials", reloaded.getCategory());
        assertEquals(7, reloaded.getPrepTimeMinutes());
    }

    @Test
    void screenActionsPersistReloadAndLeaveHistoricalRevenueUnchanged() throws Exception {
        Files.copy(Paths.get("docs", "fixtures", "completed-sales.example.json"),
                directory.resolve("completed-sales.json"));
        SwingUtilities.invokeAndWait(() -> {
            final JTabbedPane app = new AppBuilder(directory, "truck-1", ignored -> true).buildPanel();
            final Container menu = (Container) app.getComponentAt(0);
            final JTable table = find(menu, "menu.table", JTable.class);
            assertEquals(0, table.getRowCount());
            find(menu, "menu.name", JTextField.class).setText("Classic burger");
            find(menu, "menu.description", JTextArea.class).setText("Grilled patty, lettuce and house sauce");
            find(menu, "menu.price", JTextField.class).setText("9.50");
            find(menu, "menu.save", JButton.class).doClick();
            assertEquals(1, table.getRowCount());
            assertEquals(950L, table.getValueAt(0, 1));
            assertEquals("", find(menu, "menu.name", JTextField.class).getText());

            table.setRowSelectionInterval(0, 0);
            find(menu, "menu.edit", JButton.class).doClick();
            find(menu, "menu.price", JTextField.class).setText("-1");
            find(menu, "menu.save", JButton.class).doClick();
            assertEquals(950L, table.getValueAt(0, 1));
            assertEquals("-1", find(menu, "menu.price", JTextField.class).getText());
            find(menu, "menu.price", JTextField.class).setText("10.25");
            find(menu, "menu.save", JButton.class).doClick();
            assertEquals(1025L, table.getValueAt(0, 1));
            table.setRowSelectionInterval(0, 0);
            find(menu, "menu.availability", JButton.class).doClick();
            assertEquals("Sold out", table.getValueAt(0, 2));

            final JTabbedPane reopened = new AppBuilder(directory, "truck-1", ignored -> true).buildPanel();
            final Container reopenedMenu = (Container) reopened.getComponentAt(0);
            final JTable reopenedTable = find(reopenedMenu, "menu.table", JTable.class);
            assertEquals(1, reopenedTable.getRowCount());
            assertEquals(1025L, reopenedTable.getValueAt(0, 1));
            assertEquals("Sold out", reopenedTable.getValueAt(0, 2));
            reopenedTable.setRowSelectionInterval(0, 0);
            render(reopened, "menu.png");
            find(reopenedMenu, "menu.archive", JButton.class).doClick();
            assertEquals(0, reopenedTable.getRowCount());
            find(reopenedMenu, "menu.showArchived", JCheckBox.class).doClick();
            assertEquals("Archived", reopenedTable.getValueAt(0, 2));
            reopenedTable.setRowSelectionInterval(0, 0);
            assertFalse(find(reopenedMenu, "menu.edit", JButton.class).isEnabled());
            assertFalse(find(reopenedMenu, "menu.availability", JButton.class).isEnabled());
            final MenuItem saved = new JsonMenuDataAccessObject(directory).getAllForTruck("truck-1").get(0);
            assertTrue(saved.isArchived());
            assertFalse(saved.isAvailable());

            reopened.setSelectedIndex(1);
            final Container sales = (Container) reopened.getComponentAt(1);
            find(sales, "sales.from", JTextField.class).setText("2026-11-19");
            find(sales, "sales.to", JTextField.class).setText("2026-11-20");
            find(sales, "sales.refresh", JButton.class).doClick();
            assertEquals("$32.50", find(sales, "sales.revenue", JLabel.class).getText());
            assertEquals("2", find(sales, "sales.orders", JLabel.class).getText());
            assertEquals("4", find(sales, "sales.items", JLabel.class).getText());
            assertEquals(2, find(sales, "sales.table", JTable.class).getRowCount());
            render(reopened, "sales-summary.png");

            find(sales, "sales.from", JTextField.class).setText("2026-11-21");
            find(sales, "sales.refresh", JButton.class).doClick();
            assertEquals("—", find(sales, "sales.revenue", JLabel.class).getText());
            assertEquals(0, find(sales, "sales.table", JTable.class).getRowCount());
        });
    }

    @Test
    void retryAfterCommittedAddWithLostAcknowledgementDoesNotCreateAnotherItem() throws Exception {
        final LostAcknowledgementMenuDataAccess storage = new LostAcknowledgementMenuDataAccess(directory);
        SwingUtilities.invokeAndWait(() -> {
            final JTabbedPane app = new AppBuilder(directory, "truck-1", ignored -> true,
                    storage, truck -> Collections.emptyList()).buildPanel();
            final Container menu = (Container) app.getComponentAt(0);
            final JTable table = find(menu, "menu.table", JTable.class);
            final JTextField name = find(menu, "menu.name", JTextField.class);
            final JTextArea description = find(menu, "menu.description", JTextArea.class);
            final JTextField price = find(menu, "menu.price", JTextField.class);
            final JButton save = find(menu, "menu.save", JButton.class);
            name.setText("Classic burger");
            description.setText("Grilled patty");
            price.setText("9.50");

            // The server commits the first create, but the client receives only an I/O failure.
            save.doClick();
            final List<MenuItem> committed = storage.getAllForTruck("truck-1");
            assertEquals(1, committed.size());
            final String committedId = committed.get(0).getId();
            assertEquals(0, table.getRowCount(), "A failed acknowledgement cannot be reported as success.");
            assertTrue(find(menu, "menu.message", JTextArea.class).getText().contains("Could not confirm"));
            assertEquals("Classic burger", name.getText());

            // Refresh may reveal the committed row; it must not turn the still-open form into a new create.
            find(menu, "menu.refresh", JButton.class).doClick();
            assertEquals(1, table.getRowCount());
            price.setText("12.00");
            save.doClick();
            assertEquals(950L, table.getValueAt(0, 1));
            assertEquals("12.00", price.getText());
            assertTrue(find(menu, "menu.message", JTextArea.class).getText().contains("different details"));
            price.setText("9.50");
            save.doClick();
            final List<MenuItem> retried = storage.getAllForTruck("truck-1");
            assertEquals(1, retried.size(),
                    "Retrying the same Add form must reuse its create identity after a lost acknowledgement.");
            assertEquals(committedId, retried.get(0).getId());
            assertEquals(1, table.getRowCount());
            assertEquals("", name.getText());

            // Identical values on an explicitly new form are a new item, not deduplication by name.
            find(menu, "menu.new", JButton.class).doClick();
            name.setText("Classic burger");
            description.setText("Grilled patty");
            price.setText("9.50");
            save.doClick();
            assertEquals(2, table.getRowCount());
        });
        final List<MenuItem> reopened = new JsonMenuDataAccessObject(directory).getAllForTruck("truck-1");
        assertEquals(2, reopened.size(),
                "The retry and the separate new form must also have the correct persisted result.");
        assertNotEquals(reopened.get(0).getId(), reopened.get(1).getId());
        assertTrue(reopened.stream().allMatch(item -> "Classic burger".equals(item.getName())));
    }

    @Test
    void salesAreReadOncePerVisitToTheSummaryTab() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            CurrentSession session = new CurrentSession();
            session.logIn("owner-1", "truck-1");
            AtomicInteger reads = new AtomicInteger();
            AppContext context = new AppContext(directory, session, new JsonMenuDataAccessObject(directory), truck -> {
                reads.incrementAndGet();
                return Collections.emptyList();
            });
            JTabbedPane tabs = new JTabbedPane();
            new MenuModule(context, ignored -> true).addTabs(tabs);
            assertEquals(0, reads.get(), "Opening the menu should only load menu data.");

            tabs.setSelectedIndex(tabs.indexOfTab("Sales summary"));
            assertEquals(1, reads.get());
            tabs.setSelectedIndex(tabs.indexOfTab("Menu"));
            assertEquals(1, reads.get());
            tabs.setSelectedIndex(tabs.indexOfTab("Sales summary"));
            assertEquals(2, reads.get(), "Returning to the summary should pick up new sales.");
        });
    }

    @Test
    void everyAreaAddsItsTabsInOrder() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            final JTabbedPane app = new AppBuilder(directory, "truck-1").buildPanel();
            final String[] expected = {"Menu", "Sales summary", "New order", "Cooking", "Analysis", "Settings"};
            assertEquals(expected.length, app.getTabCount());
            for (int index = 0; index < expected.length; index++) {
                assertEquals(expected[index], app.getTitleAt(index));
            }
        });
    }

    @Test
    void standaloneTruckContextDoesNotListOrChangeAnotherTrucksMenu() throws Exception {
        new JsonMenuDataAccessObject(directory).save(
                new MenuItem("foreign", "truck-2", "Other truck's item", "", 500, "", true, false));
        SwingUtilities.invokeAndWait(() -> {
            final JTabbedPane app = new AppBuilder(directory, "truck-1").buildPanel();
            final Container menu = (Container) app.getComponentAt(0);
            assertEquals(0, find(menu, "menu.table", JTable.class).getRowCount());
        });
        assertEquals(1, new JsonMenuDataAccessObject(directory).getAllForTruck("truck-2").size());
    }

    /** A real local store whose first write commits successfully before its acknowledgement is lost. */
    private static final class LostAcknowledgementMenuDataAccess implements MenuDataAccess {
        private final JsonMenuDataAccessObject delegate;
        private boolean loseNextAcknowledgement = true;

        LostAcknowledgementMenuDataAccess(Path directory) {
            delegate = new JsonMenuDataAccessObject(directory);
        }

        @Override
        public MenuItem get(String itemId) { return delegate.get(itemId); }

        @Override
        public List<MenuItem> getAllForTruck(String truckId) { return delegate.getAllForTruck(truckId); }

        @Override
        public void save(MenuItem item) { delegate.save(item); }

        @Override
        public MenuItem createIfAbsent(MenuItem item) {
            final MenuItem saved = delegate.createIfAbsent(item);
            if (loseNextAcknowledgement) {
                loseNextAcknowledgement = false;
                throw new DataAccessException("The response was lost after the server committed the item.");
            }
            return saved;
        }
    }

    private static <T extends Component> T find(Container root, String name, Class<T> type) {
        final T result = findOrNull(root, name, type);
        if (result == null) {
            throw new AssertionError("Missing UI component: " + name);
        }
        return result;
    }

    private static <T extends Component> T findOrNull(Container root, String name, Class<T> type) {
        for (Component component : root.getComponents()) {
            if (name.equals(component.getName())) {
                return type.cast(component);
            }
            if (component instanceof Container) {
                final T result = findOrNull((Container) component, name, type);
                if (result != null) {
                    return result;
                }
            }
        }
        return null;
    }

    private static void render(JComponent panel, String filename) {
        try {
            panel.setSize(1180, 750);
            layout(panel);
            final BufferedImage image = new BufferedImage(1180, 750, BufferedImage.TYPE_INT_RGB);
            final Graphics2D graphics = image.createGraphics();
            panel.printAll(graphics);
            graphics.dispose();
            final Path output = Paths.get("target", "ui-preview");
            Files.createDirectories(output);
            ImageIO.write(image, "png", output.resolve(filename).toFile());
        }
        catch (Exception exception) {
            throw new AssertionError("Unable to render the assembled panel", exception);
        }
    }

    private static void layout(Container container) {
        container.doLayout();
        for (Component component : container.getComponents()) {
            if (component instanceof Container) {
                layout((Container) component);
            }
        }
    }
}
