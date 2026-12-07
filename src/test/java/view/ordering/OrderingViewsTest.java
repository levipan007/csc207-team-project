package view.ordering;

import interface_adapter.ordering.new_order.MenuOption;
import interface_adapter.ordering.order_board.OrderBoardViewModel;
import interface_adapter.ordering.preview.PreviewOrderingController;
import java.awt.Component;
import java.awt.Container;
import java.awt.event.MouseEvent;
import java.awt.event.MouseListener;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Arrays;
import javax.swing.JButton;
import javax.swing.JLabel;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class OrderingViewsTest {
    private static final Clock CLOCK = Clock.fixed(Instant.parse("2026-11-29T18:00:00Z"), ZoneOffset.UTC);

    @Test
    void itemLinesSplitQuantityNameAndNote() {
        assertEquals(Arrays.asList("2", "Burger", "No onions"), texts(OrderLine.fromItemLine("2 × Burger (No onions)")));
        assertEquals(Arrays.asList("1", "Tacos (3)"), texts(OrderLine.fromItemLine("1 × Tacos (3)")));
        assertEquals(Arrays.asList("1", "Mystery"), texts(OrderLine.fromItemLine("Mystery")));
    }

    @Test
    void tappingCardsBuildsAnOrderThatLandsOnTheCookingBoard() {
        final OrderBoardViewModel board = new OrderBoardViewModel();
        final PreviewOrderingController controller = new PreviewOrderingController(board, CLOCK, 515);
        final NewOrderView order = new NewOrderView(Arrays.asList(
                new MenuOption("b", "Burger", 1250, "Mains", true),
                new MenuOption("c", "Churros", 450, "Desserts", false)), controller);
        final CookingBoardView cooking = new CookingBoardView(board, controller, CLOCK);
        final JButton place = find(order, "order.place", JButton.class);
        assertFalse(place.isEnabled());

        tapCard(order, "Burger");
        tapCard(order, "Burger");
        tapCard(order, "Churros");
        assertEquals("$25.00", find(order, "order.total", JLabel.class).getText());
        assertNotNull(find(order, "order.stepper.Burger", Component.class));
        assertNull(find(order, "order.stepper.Churros", Component.class));

        place.doClick();
        assertEquals("$0.00", find(order, "order.total", JLabel.class).getText());
        assertEquals("2 × Burger", board.getState().getTickets().get(0).getItemLines().get(0));
        find(cooking, "cooking.action.515", JButton.class).doClick();
        assertEquals("IN_PROGRESS", board.getState().getTickets().get(0).getStatus());
        assertTrue(find(cooking, "cooking.action.515", JButton.class).getText().contains("ready"));
    }

    private static void tapCard(Container root, String name) {
        final Container cell = find(root, "order.item." + name, Container.class);
        final Component card = cell.getComponent(cell.getComponentCount() - 1);
        for (MouseListener listener : card.getMouseListeners()) {
            listener.mouseClicked(new MouseEvent(card, MouseEvent.MOUSE_CLICKED, 0, 0, 10, 60, 1, false));
        }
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
