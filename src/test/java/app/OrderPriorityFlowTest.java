package app;

import data_access.JsonCompletedSalesDataAccessObject;
import data_access.JsonMenuDataAccessObject;
import data_access.JsonOrderDataAccessObject;
import entity.Order;
import entity.OrderItem;
import interface_adapter.session.CurrentSession;
import java.awt.Component;
import java.awt.Container;
import java.nio.file.Path;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JTabbedPane;
import javax.swing.SwingUtilities;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

/** Order priority on the real Cooking screen: labels appear on the tickets and follow the orders. */
class OrderPriorityFlowTest {
    private static final Instant NOON = Instant.parse("2026-12-07T17:00:00Z");
    private static final Clock CLOCK = Clock.fixed(NOON.plusSeconds(1800), ZoneOffset.UTC);

    @TempDir
    Path directory;

    @Test
    void ticketsShowTheirPlaceAndItMovesWhenAnOrderStartsCooking() throws Exception {
        final JsonOrderDataAccessObject orders = new JsonOrderDataAccessObject(directory);
        orders.save(order("first", 1, NOON));
        orders.save(order("second", 2, NOON.plusSeconds(300)));

        SwingUtilities.invokeAndWait(() -> {
            final Container cooking = build();
            assertEquals("Cook 1st · Waiting to start", label(cooking, "cooking.priority.1"));
            assertEquals("Cook 2nd · Waiting to start", label(cooking, "cooking.priority.2"));

            // Starting the newer order first puts it at the top: finish what was started.
            find(cooking, "cooking.action.2", JButton.class).doClick();
            assertEquals("Cook 1st · Already cooking", label(cooking, "cooking.priority.2"));
            assertEquals("Cook 2nd · Waiting to start", label(cooking, "cooking.priority.1"));

            // Once it is ready it needs no more cooking, so it loses its label.
            find(cooking, "cooking.action.2", JButton.class).doClick();
            assertNull(find(cooking, "cooking.priority.2", JLabel.class));
            assertEquals("Cook 1st · Waiting to start", label(cooking, "cooking.priority.1"));
        });
    }

    /** The Cooking tab of the app, with ordering and analysis wired as in AppBuilder. */
    private Container build() {
        final CurrentSession session = new CurrentSession();
        session.logIn("owner-1", "truck-1");
        final AppContext context = new AppContext(directory, session, new JsonMenuDataAccessObject(directory),
                new JsonCompletedSalesDataAccessObject(directory));
        final JTabbedPane tabs = new JTabbedPane();
        final OrderingModule ordering = new OrderingModule(context, label -> true, CLOCK, number -> { });
        ordering.addTabs(tabs);
        new AnalysisModule(context, ordering).addTabs(tabs);
        return (Container) tabs.getComponentAt(tabs.indexOfTab("Cooking"));
    }

    private static Order order(String id, int number, Instant placedAt) {
        return new Order(id, "truck-1", number, List.of(new OrderItem("burger", "Burger", 1250, 1, "")), placedAt);
    }

    private static String label(Container root, String name) {
        final JLabel label = find(root, name, JLabel.class);
        assertNotNull(label, name);
        return label.getText();
    }

    private static <T extends Component> T find(Container root, String name, Class<T> type) {
        for (Component component : root.getComponents()) {
            if (type.isInstance(component) && name.equals(component.getName())) {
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
