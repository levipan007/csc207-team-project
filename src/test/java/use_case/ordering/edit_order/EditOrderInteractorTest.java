package use_case.ordering.edit_order;

import entity.MenuItem;
import entity.Order;
import entity.OrderItem;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import use_case.ordering.FakeMenu;
import use_case.ordering.InMemoryOrderDataAccessObject;
import use_case.ordering.order.OrderData;
import use_case.ordering.order.OrderLineRequest;
import java.time.Instant;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class EditOrderInteractorTest {
    private static final Instant PLACED = Instant.parse("2026-12-06T18:00:00Z");

    private InMemoryOrderDataAccessObject orders;
    private FakeMenu menu;
    private Recorder presenter;
    private EditOrderInteractor interactor;
    private int savesBefore;

    @BeforeEach
    void setUp() {
        orders = new InMemoryOrderDataAccessObject();
        menu = new FakeMenu().with("burger", "Burger", 1400).with("pop", "Pop", 250);
        presenter = new Recorder();
        interactor = new EditOrderInteractor(orders, menu, presenter);
        // Burger was 1250 when ordered; the menu price has since gone up to 1400.
        orders.save(new Order("o1", "truck-1", 3, List.of(new OrderItem("burger", "Burger", 1250, 1, "")), PLACED));
        savesBefore = orders.getSaveCount();
    }

    @Test
    void replacesTheLinesKeepingTheOrderedPriceForItemsAlreadyInIt() {
        edit("o1", line("burger", 2, "No onions"), line("pop", 1, ""));

        assertNotNull(presenter.success);
        assertEquals(3, presenter.success.getOrderNumber());
        assertEquals(2 * 1250 + 250, presenter.success.getTotalCents());
        final Order saved = orders.findOrder("truck-1", "o1").orElseThrow();
        assertEquals(2, saved.getItems().size());
        assertEquals("No onions", saved.getItems().get(0).getNote());
        assertEquals(1250, saved.getItems().get(0).getUnitPriceCents());
    }

    @Test
    void canEditWhileCooking() {
        final Order order = orders.findOrder("truck-1", "o1").orElseThrow();
        order.startCooking();
        orders.save(order);
        savesBefore = orders.getSaveCount();

        edit("o1", line("pop", 2, ""));

        assertNotNull(presenter.success);
        assertEquals("IN_PROGRESS", presenter.success.getStatus());
    }

    @Test
    void readyOrFinishedOrdersCannotBeEdited() {
        final Order order = orders.findOrder("truck-1", "o1").orElseThrow();
        order.startCooking();
        order.markReady(PLACED.plusSeconds(60));
        orders.save(order);
        savesBefore = orders.getSaveCount();

        edit("o1", line("pop", 1, ""));

        assertFailure("Order #3 is ready, so it can't be edited.");
    }

    @Test
    void removingEveryLineIsRefused() {
        interactor.execute(new EditOrderInputData("truck-1", "o1", Collections.emptyList()));
        assertFailure("Cancel the order instead");
    }

    @Test
    void newlyAddedItemsMustBeOnTheMenuAndAvailable() {
        menu.with(new MenuItem("fries", "truck-1", "Fries", "", 500, "", false, false));
        edit("o1", line("burger", 1, ""), line("fries", 1, ""));
        assertFailure("Sold out: Fries. Remove it");

        edit("o1", line("missing", 1, ""));
        assertFailure("no longer on the menu");
    }

    @Test
    void anItemAlreadyInTheOrderCanStayEvenIfItSoldOutSince() {
        menu.with(new MenuItem("burger", "truck-1", "Burger", "", 1400, "", false, false));
        edit("o1", line("burger", 3, ""));
        assertNotNull(presenter.success);
        assertEquals(3 * 1250, presenter.success.getTotalCents());
    }

    @Test
    void missingOrOtherTrucksOrderIsNotFound() {
        edit("nope", line("burger", 1, ""));
        assertFailure("not found");
        interactor.execute(new EditOrderInputData("truck-2", "o1", List.of(line("burger", 1, ""))));
        assertFailure("not found");
    }

    @Test
    void badLinesAreRefused() {
        edit("o1", line("burger", 0, ""));
        assertFailure("Quantity must be at least 1");
        edit("o1", line("", 1, ""));
        assertFailure("Each line needs a menu item");
        interactor.execute(null);
        assertFailure("Choose an order");
    }

    @Test
    void saveFailureKeepsTheOldOrder() {
        orders.failNextSave();
        edit("o1", line("pop", 1, ""));
        assertFailure("Could not save the order");
        assertEquals("burger", orders.findOrder("truck-1", "o1").orElseThrow().getItems().get(0).getMenuItemId());
    }

    private void edit(String orderId, OrderLineRequest... lines) {
        presenter.success = null;
        interactor.execute(new EditOrderInputData("truck-1", orderId, Arrays.asList(lines)));
    }

    private void assertFailure(String expected) {
        assertNull(presenter.success);
        assertNotNull(presenter.failure);
        assertTrue(presenter.failure.contains(expected), presenter.failure);
        presenter.failure = null;
        assertEquals(savesBefore, orders.getSaveCount());
    }

    private static OrderLineRequest line(String id, int quantity, String note) {
        return new OrderLineRequest(id, quantity, note);
    }

    private static final class Recorder implements EditOrderOutputBoundary {
        private OrderData success;
        private String failure;

        @Override
        public void prepareSuccessView(EditOrderOutputData outputData) {
            success = outputData.getOrder();
        }

        @Override
        public void prepareFailView(String message) {
            failure = message;
        }
    }
}
