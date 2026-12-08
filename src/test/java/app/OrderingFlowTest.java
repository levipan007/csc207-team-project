package app;

import data_access.JsonCompletedSalesDataAccessObject;
import data_access.JsonMenuDataAccessObject;
import data_access.JsonOrderDataAccessObject;
import entity.CompletedSale;
import entity.MenuItem;
import entity.Order;
import interface_adapter.session.CurrentSession;
import java.awt.Component;
import java.awt.Container;
import java.awt.event.MouseEvent;
import java.awt.event.MouseListener;
import java.nio.file.Path;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Executor;
import java.util.function.Predicate;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JRootPane;
import javax.swing.JTabbedPane;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import use_case.ordering.order.OrderDay;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Drives the New order and Cooking tabs on real JSON storage, from tapping tiles to a recorded sale. */
class OrderingFlowTest {
    private static final Clock CLOCK = Clock.fixed(Instant.parse("2026-12-06T18:00:00Z"), ZoneOffset.UTC);

    @TempDir
    Path directory;

    private JsonMenuDataAccessObject menu;
    private final List<Integer> announced = new ArrayList<>();
    private final List<String> cancelAsked = new ArrayList<>();
    private JTabbedPane tabs;
    private JRootPane root;
    private Predicate<String> confirmation = label -> cancelAsked.add(label);
    private Clock clock = CLOCK;
    private Container newOrder;
    private Container cooking;

    @BeforeEach
    void setUp() {
        menu = new JsonMenuDataAccessObject(directory);
        menu.save(new MenuItem("burger", "truck-1", "Burger", "", 1250, "", true, false, "Mains", 8));
        menu.save(new MenuItem("pop", "truck-1", "Pop", "", 250, "", true, false, "Drinks", 0));
        menu.save(new MenuItem("churros", "truck-1", "Churros", "", 450, "", false, false, "Desserts", 3));
        menu.save(new MenuItem("old", "truck-1", "Old taco", "", 900, "", false, true, "Mains", 5));
    }

    @Test
    void anOrderGoesFromTheGridThroughTheBoardToASale() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            build();
            assertEquals("Order #1", label(newOrder, "order.title"));
            assertNotNull(find(newOrder, "order.item.Burger", Container.class));
            assertNull(find(newOrder, "order.item.Old taco", Container.class), "archived items are hidden");

            tapCard("Burger");
            tapCard("Burger");
            tapCard("Pop");
            tapCard("Churros");
            assertEquals("$27.50", label(newOrder, "order.total"), "sold-out Churros can't be tapped");
            button(newOrder, "order.place").doClick();

            assertEquals("Order #1 placed.", label(newOrder, "order.message"));
            assertEquals("$0.00", label(newOrder, "order.total"));
            assertEquals("Order #2", label(newOrder, "order.title"));
            assertEquals("Start cooking", button(cooking, "cooking.action.1").getText());

            button(cooking, "cooking.action.1").doClick();
            assertEquals("Mark ready", button(cooking, "cooking.action.1").getText());
            assertTrue(announced.isEmpty());

            button(cooking, "cooking.action.1").doClick();
            assertEquals(List.of(1), announced);
            assertEquals("Hand over", button(cooking, "cooking.action.1").getText());
            openTicket(1);
            assertNull(find(root, "cooking.edit.1", JButton.class), "ready orders can't be edited");
            button(root, "cooking.close.1").doClick();
            assertNull(find(root, "cooking.details.1", Container.class));

            button(cooking, "cooking.action.1").doClick();
            assertNull(find(cooking, "cooking.action.1", JButton.class));
            assertEquals("Order #1 handed over.", label(cooking, "cooking.message"));
        });

        final List<CompletedSale> sales = new JsonCompletedSalesDataAccessObject(directory)
                .findCompletedSales("truck-1");
        assertEquals(1, sales.size());
        assertEquals(2750, sales.get(0).totalCents());
        assertEquals(3, sales.get(0).totalUnits());
        assertTrue(new JsonOrderDataAccessObject(directory).findOpenOrders("truck-1").isEmpty());
    }

    @Test
    void aNoteTypedInTheCartIsSavedAndShownOnTheTicket() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            build();
            tapCard("Burger");
            tapCard("Pop");
            button(newOrder, "order.addNote.Burger").doClick();
            final JTextField note = find(newOrder, "order.note.Burger", JTextField.class);
            assertNotNull(note);
            note.setText("  No onions ");
            note.postActionEvent();
            assertEquals("Edit note", button(newOrder, "order.addNote.Burger").getText());
            assertTrue(hasText(newOrder, "No onions"));

            // Clearing a note removes it.
            button(newOrder, "order.addNote.Pop").doClick();
            final JTextField popNote = find(newOrder, "order.note.Pop", JTextField.class);
            popNote.setText("Extra ice");
            popNote.postActionEvent();
            button(newOrder, "order.addNote.Pop").doClick();
            final JTextField cleared = find(newOrder, "order.note.Pop", JTextField.class);
            cleared.setText(" ");
            cleared.postActionEvent();
            assertEquals("Add note", button(newOrder, "order.addNote.Pop").getText());

            button(newOrder, "order.place").doClick();
            assertTrue(hasText(cooking, "No onions"), "the cook sees the note");

            openTicket(1);
            button(root, "cooking.edit.1").doClick();
            assertEquals("Edit note", button(newOrder, "order.addNote.Burger").getText(),
                    "editing the order keeps its note");
        });
        final Order saved = new JsonOrderDataAccessObject(directory).findOpenOrders("truck-1").get(0);
        assertEquals("No onions", saved.getItems().get(0).getNote());
        assertEquals("", saved.getItems().get(1).getNote());
    }

    @Test
    void loadingRunsInTheBackgroundAndOnlyTouchesTheScreenOnTheSwingThread() throws Exception {
        final List<Runnable> loads = new ArrayList<>();
        final List<Runnable> screen = new ArrayList<>();
        SwingUtilities.invokeAndWait(() -> {
            build(loads::add, screen::add);
            assertEquals(1, loads.size(), "opening the app queues one load");
            assertNull(find(newOrder, "order.item.Burger", Container.class), "nothing loads on the Swing thread");

            loads.remove(0).run();
            assertEquals(2, screen.size(), "the menu and the open orders each come back once");
            assertNull(find(newOrder, "order.item.Burger", Container.class), "results wait for the Swing thread");

            screen.forEach(Runnable::run);
            screen.clear();
            assertNotNull(find(newOrder, "order.item.Burger", Container.class));
            assertEquals("Order #1", label(newOrder, "order.title"));

            tabs.setSelectedIndex(tabs.indexOfTab("Cooking"));
            tabs.setSelectedIndex(tabs.indexOfTab("New order"));
            assertEquals(1, loads.size(), "coming back to New order reloads, without waiting");
        });
    }

    @Test
    void anEmptyMenuSaysWhereToAddItems() throws Exception {
        menu = new JsonMenuDataAccessObject(directory.resolve("empty-menu"));
        SwingUtilities.invokeAndWait(() -> {
            build();
            assertTrue(hasText(newOrder, "Add items on the Menu tab to start taking orders."));
        });
    }

    @Test
    void clickingATicketShowsTheReceiptAndAsksBeforeCancelling() throws Exception {
        confirmation = null;
        SwingUtilities.invokeAndWait(() -> {
            build();
            tapCard("Burger");
            tapCard("Burger");
            tapCard("Pop");
            button(newOrder, "order.place").doClick();
            assertNull(find(cooking, "cooking.edit.1", JButton.class), "Edit and Cancel are not on the ticket");

            openTicket(1);
            assertNotNull(find(root, "cooking.details.1", Container.class));
            assertEquals("$27.50", label(root, "cooking.details.total"));
            assertTrue(hasText(root, "$25.00"), "each line shows its price");
            assertEquals("New · 0:00", label(root, "cooking.details.status"));

            button(root, "cooking.cancel.1").doClick();
            button(root, "cooking.keep.1").doClick();
            assertNotNull(find(root, "cooking.action.1", JButton.class), "keeping the order changes nothing");

            button(root, "cooking.cancel.1").doClick();
            button(root, "cooking.confirmCancel.1").doClick();
            assertNull(find(root, "cooking.details.1", Container.class));
            assertNull(find(cooking, "cooking.action.1", JButton.class));
            assertEquals("Order #1 cancelled.", label(cooking, "cooking.message"));
        });
    }

    @Test
    void theProfileMenuOpensInTheWindowAndSwitchesScreens() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            build();
            tabs.addTab("Settings", new JPanel());
            final view.shell.AppShell shell = new view.shell.AppShell(tabs, "Taco Truck", "New order", () -> { });
            root.getContentPane().removeAll();
            root.getContentPane().add(shell);
            layout(root);

            press(find(root, "shell.profile", Container.class));
            final Container menuCard = find(root, "shell.menu", Container.class);
            assertNotNull(menuCard, "the menu opens inside the window");
            release(find(root, "shell.menu.Settings", Container.class));

            assertEquals("Settings", tabs.getTitleAt(tabs.getSelectedIndex()));
            assertNull(find(root, "shell.menu", Container.class), "choosing a screen closes the menu");
        });
    }

    @Test
    void ticketTimersCountSecondsAndTurnYellowThenRedPastThePrepTime() throws Exception {
        final MovableClock moving = new MovableClock(CLOCK.instant());
        clock = moving;
        SwingUtilities.invokeAndWait(() -> {
            build();
            tapCard("Burger");
            tapCard("Pop");
            button(newOrder, "order.place").doClick();
            final view.ordering.CookingBoardView board = (view.ordering.CookingBoardView) cooking;

            // The burger takes 8 minutes and the pop 0, so the order should take 8.
            assertTimer("0:00", "on-time");
            moving.advance(Duration.ofSeconds(7 * 60 + 59));
            board.refreshTimers();
            assertTimer("7:59", "on-time");
            moving.advance(Duration.ofSeconds(1));
            board.refreshTimers();
            assertTimer("8:00", "late");
            moving.advance(Duration.ofMinutes(2));
            board.refreshTimers();
            assertTimer("10:00", "very-late");
            openTicket(1);
            moving.advance(Duration.ofSeconds(5));
            board.refreshTimers();
            assertEquals("New · 10:05", label(root, "cooking.details.status"), "the open order ticks too");

            button(cooking, "cooking.action.1").doClick();
            button(cooking, "cooking.action.1").doClick();
            assertTimer("10:05", "neutral");
        });
    }

    private void assertTimer(String text, String state) {
        final JLabel timer = find(cooking, "cooking.timer.1", JLabel.class);
        assertNotNull(timer);
        assertEquals(text, timer.getText());
        assertEquals(state, timer.getClientProperty("timer.state"));
    }

    /** A clock the test moves forward by hand. */
    private static final class MovableClock extends Clock {
        private Instant now;

        MovableClock(Instant start) {
            now = start;
        }

        void advance(Duration amount) {
            now = now.plus(amount);
        }

        @Override
        public java.time.ZoneId getZone() {
            return ZoneOffset.UTC;
        }

        @Override
        public Clock withZone(java.time.ZoneId zone) {
            return this;
        }

        @Override
        public Instant instant() {
            return now;
        }
    }

    @Test
    void emptyLanesSayWhatGoesThere() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            build();
            assertEquals("New orders show up here.", label(cooking, "cooking.empty.New"));
            assertNotNull(find(cooking, "cooking.empty.Ready", JLabel.class));

            tapCard("Burger");
            button(newOrder, "order.place").doClick();

            assertNull(find(cooking, "cooking.empty.New", JLabel.class));
            assertNotNull(find(cooking, "cooking.empty.In progress", JLabel.class));
        });
    }

    @Test
    void editingFromTheBoardReloadsTheCartAndSavesTheChanges() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            build();
            tapCard("Burger");
            button(newOrder, "order.place").doClick();
            tabs.setSelectedIndex(1);

            openTicket(1);
            button(root, "cooking.edit.1").doClick();

            assertEquals(newOrder, tabs.getSelectedComponent());
            assertEquals("Edit order #1", label(newOrder, "order.title"));
            assertEquals("Save changes", button(newOrder, "order.place").getText());
            assertEquals("$12.50", label(newOrder, "order.total"));
            tapCard("Pop");
            button(newOrder, "order.place").doClick();

            assertEquals("Order #1 updated.", label(newOrder, "order.message"));
            assertEquals("Order #2", label(newOrder, "order.title"));
        });
        final Order saved = new JsonOrderDataAccessObject(directory).findOpenOrders("truck-1").get(0);
        assertEquals(2, saved.getItems().size());
        assertEquals(1500, saved.totalCents());
    }

    @Test
    void cancellingAsksFirstAndTakesTheTicketOff() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            build();
            tapCard("Pop");
            button(newOrder, "order.place").doClick();

            openTicket(1);
            button(root, "cooking.cancel.1").doClick();

            assertEquals(List.of("order #1"), cancelAsked);
            assertNull(find(root, "cooking.details.1", Container.class), "the order closes after cancelling");
            assertNull(find(cooking, "cooking.action.1", JButton.class));
            assertEquals("Order #1 cancelled.", label(cooking, "cooking.message"));
        });
        final JsonOrderDataAccessObject orders = new JsonOrderDataAccessObject(directory);
        assertTrue(orders.findOpenOrders("truck-1").isEmpty());
        assertEquals(2, orders.nextOrderNumber("truck-1", OrderDay.start(CLOCK), OrderDay.end(CLOCK)),
                "cancelled numbers are not reused");
        assertTrue(new JsonCompletedSalesDataAccessObject(directory).findCompletedSales("truck-1").isEmpty());
    }

    @Test
    void anItemThatSellsOutAfterTheScreenLoadedIsRefused() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            build();
            tapCard("Burger");
            menu.save(new MenuItem("burger", "truck-1", "Burger", "", 1250, "", false, false, "Mains", 8));

            button(newOrder, "order.place").doClick();

            assertEquals("Sold out: Burger. Remove it to place the order.", label(newOrder, "order.message"));
            assertEquals("$12.50", label(newOrder, "order.total"), "the cart is kept so the owner can fix it");
        });
        assertTrue(new JsonOrderDataAccessObject(directory).findOpenOrders("truck-1").isEmpty());
    }

    @Test
    void openOrdersComeBackAfterRestarting() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            build();
            tapCard("Pop");
            button(newOrder, "order.place").doClick();
            button(cooking, "cooking.action.1").doClick();
        });
        SwingUtilities.invokeAndWait(() -> {
            build();
            assertEquals("Mark ready", button(cooking, "cooking.action.1").getText());
            assertEquals("Order #2", label(newOrder, "order.title"));
        });
    }

    @Test
    void rendersTheOrderingScreensForReview() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            build();
            tapCard("Pop");
            button(newOrder, "order.place").doClick();
            tapCard("Burger");
            tapCard("Burger");
            button(newOrder, "order.place").doClick();
            button(cooking, "cooking.action.1").doClick();
            tapCard("Burger");
            tapCard("Pop");
            final view.shell.AppShell shell = new view.shell.AppShell(tabs, "Taco Truck", "New order", () -> { });
            render(shell, "new-order.png");
            shell.show("Cooking");
            render(shell, "cooking.png");
        });
        assertTrue(java.nio.file.Files.exists(java.nio.file.Paths.get("target", "ui-preview", "cooking.png")));
    }

    private static void render(javax.swing.JComponent panel, String filename) {
        try {
            panel.setSize(1180, 750);
            layout(panel);
            final java.awt.image.BufferedImage image =
                    new java.awt.image.BufferedImage(1180, 750, java.awt.image.BufferedImage.TYPE_INT_RGB);
            final java.awt.Graphics2D graphics = image.createGraphics();
            panel.printAll(graphics);
            graphics.dispose();
            final Path output = java.nio.file.Paths.get("target", "ui-preview");
            java.nio.file.Files.createDirectories(output);
            javax.imageio.ImageIO.write(image, "png", output.resolve(filename).toFile());
        }
        catch (java.io.IOException exception) {
            throw new AssertionError("Unable to render " + filename, exception);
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

    private void build() {
        build(Runnable::run, Runnable::run);
    }

    private void build(Executor loads, Executor screen) {
        final CurrentSession session = new CurrentSession();
        session.logIn("owner-1", "truck-1");
        final AppContext context = new AppContext(directory, session, menu,
                new JsonCompletedSalesDataAccessObject(directory));
        tabs = new JTabbedPane();
        new OrderingModule(context, confirmation, clock, announced::add, loads, screen).addTabs(tabs);
        // A root pane, as in a window, so the order details can open over the board.
        root = new JRootPane();
        root.getContentPane().add(tabs);
        root.setSize(1180, 750);
        newOrder = (Container) tabs.getComponentAt(tabs.indexOfTab("New order"));
        cooking = (Container) tabs.getComponentAt(tabs.indexOfTab("Cooking"));
    }

    /** Clicks a ticket on the board, which opens the order over it. */
    private void openTicket(int number) {
        layout(root);
        release(find(cooking, "cooking.ticket." + number, Container.class));
        layout(root);
    }

    private static void press(Component target) {
        assertNotNull(target);
        for (MouseListener listener : target.getMouseListeners()) {
            listener.mousePressed(new MouseEvent(target, MouseEvent.MOUSE_PRESSED, 0, 0, 5, 5, 1, false));
        }
    }

    private static void release(Component target) {
        assertNotNull(target);
        for (MouseListener listener : target.getMouseListeners()) {
            listener.mouseReleased(new MouseEvent(target, MouseEvent.MOUSE_RELEASED, 0, 0, 5, 5, 1, false));
        }
    }

    private void tapCard(String name) {
        final Container cell = find(newOrder, "order.item." + name, Container.class);
        assertNotNull(cell, name);
        final Component card = cell.getComponent(cell.getComponentCount() - 1);
        for (MouseListener listener : card.getMouseListeners()) {
            listener.mouseClicked(new MouseEvent(card, MouseEvent.MOUSE_CLICKED, 0, 0, 10, 60, 1, false));
        }
    }

    private static JButton button(Container root, String name) {
        final JButton button = find(root, name, JButton.class);
        assertNotNull(button, name);
        assertTrue(button.isEnabled(), name + " is disabled");
        return button;
    }

    private static boolean hasText(Container root, String text) {
        for (Component component : root.getComponents()) {
            if (component instanceof JLabel && text.equals(((JLabel) component).getText())) {
                return true;
            }
            if (component instanceof Container && hasText((Container) component, text)) {
                return true;
            }
        }
        return false;
    }

    private static String label(Container root, String name) {
        final JLabel label = find(root, name, JLabel.class);
        assertNotNull(label, name);
        return label.getText();
    }

    private static <T> T find(Container root, String name, Class<T> type) {
        for (Component component : root.getComponents()) {
            if (name.equals(component.getName()) && type.isInstance(component)) {
                return type.cast(component);
            }
            if (component instanceof Container) {
                final T found = find((Container) component, name, type);
                if (found != null) {
                    return found;
                }
            }
        }
        return null;
    }
}
