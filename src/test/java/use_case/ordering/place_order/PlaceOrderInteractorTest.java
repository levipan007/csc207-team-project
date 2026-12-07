package use_case.ordering.place_order;

import entity.MenuItem;
import entity.Order;
import entity.OrderStatus;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import use_case.ordering.FakeMenu;
import use_case.ordering.InMemoryOrderDataAccessObject;
import use_case.ordering.order.OrderData;
import use_case.ordering.order.OrderLineRequest;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PlaceOrderInteractorTest {
    private static final Instant NOW = Instant.parse("2026-12-06T18:30:00Z");

    private InMemoryOrderDataAccessObject orders;
    private FakeMenu menu;
    private Recorder presenter;
    private PlaceOrderInteractor interactor;
    private int nextId;

    @BeforeEach
    void setUp() {
        orders = new InMemoryOrderDataAccessObject();
        menu = new FakeMenu().with("burger", "Burger", 1250).with("pop", "Pop", 250);
        presenter = new Recorder();
        interactor = new PlaceOrderInteractor(orders, menu, presenter, Clock.fixed(NOW, ZoneOffset.UTC),
                () -> "order-" + ++nextId);
    }

    @Test
    void placesAnOrderWithMenuNamesAndPricesAndTheNextNumber() {
        place(line("burger", 2, "No onions"), line("pop", 1, null));

        final OrderData placed = presenter.success;
        assertNotNull(placed);
        assertEquals(1, placed.getOrderNumber());
        assertEquals("PLACED", placed.getStatus());
        assertEquals(NOW, placed.getCreatedAt());
        assertEquals(2750, placed.getTotalCents());
        assertEquals("Burger", placed.getLines().get(0).getName());
        assertEquals("No onions", placed.getLines().get(0).getNote());

        final Order saved = orders.findOrder("truck-1", "order-1").orElseThrow();
        assertEquals(OrderStatus.PLACED, saved.getStatus());
        assertEquals(2750, saved.totalCents());
    }

    @Test
    void orderNumbersCountUp() {
        place(line("burger", 1, ""));
        place(line("pop", 1, ""));
        assertEquals(2, presenter.success.getOrderNumber());
    }

    @Test
    void orderNumbersStartAgainAtOneTheNextDay() {
        place(line("burger", 1, ""));
        place(line("pop", 1, ""));
        // 18:30 UTC the next day, so a new day in UTC.
        interactor = new PlaceOrderInteractor(orders, menu, presenter,
                Clock.fixed(NOW.plus(Duration.ofDays(1)), ZoneOffset.UTC), () -> "order-" + ++nextId);
        place(line("burger", 1, ""));
        assertEquals(1, presenter.success.getOrderNumber());
    }

    @Test
    void theDayFollowsTheTrucksTimeZone() {
        // 23:30 and 00:30 in Toronto are the same UTC day but different local days.
        final ZoneId toronto = ZoneId.of("America/Toronto");
        final Instant lateNight = Instant.parse("2026-12-07T04:30:00Z");
        interactor = new PlaceOrderInteractor(orders, menu, presenter, Clock.fixed(lateNight, toronto),
                () -> "order-" + ++nextId);
        place(line("burger", 1, ""));
        interactor = new PlaceOrderInteractor(orders, menu, presenter,
                Clock.fixed(lateNight.plus(Duration.ofHours(1)), toronto), () -> "order-" + ++nextId);
        place(line("burger", 1, ""));
        assertEquals(1, presenter.success.getOrderNumber());
    }

    @Test
    void emptyOrderIsRefused() {
        interactor.execute(new PlaceOrderInputData("truck-1", Collections.emptyList()));
        assertFailure("Add at least one item");
        interactor.execute(new PlaceOrderInputData("truck-1", null));
        assertFailure("Add at least one item");
    }

    @Test
    void soldOutItemsAreNamedAndNothingIsSaved() {
        menu.with(new MenuItem("fries", "truck-1", "Fries", "", 500, "", false, false));
        menu.with(new MenuItem("churros", "truck-1", "Churros", "", 450, "", false, false));

        place(line("burger", 1, ""), line("fries", 1, ""), line("churros", 2, ""));

        assertFailure("Sold out: Fries, Churros. Remove them");
    }

    @Test
    void archivedMissingOrOtherTruckItemsAreRefused() {
        menu.with(new MenuItem("old", "truck-1", "Old taco", "", 900, "", false, true));
        menu.with(new MenuItem("theirs", "truck-2", "Their burger", "", 900, "", true, false));

        place(line("old", 1, ""));
        assertFailure("no longer on the menu");
        place(line("missing", 1, ""));
        assertFailure("no longer on the menu");
        place(line("theirs", 1, ""));
        assertFailure("no longer on the menu");
    }

    @Test
    void itemIsCheckedAgainOnSubmitNotTrustedFromTheScreen() {
        // The screen showed Burger as available; it sold out before the owner pressed Place order.
        menu.with(new MenuItem("burger", "truck-1", "Burger", "", 1250, "", false, false));
        place(line("burger", 1, ""));
        assertFailure("Sold out: Burger. Remove it");
    }

    @Test
    void badQuantityOrBlankItemIsRefused() {
        place(line("burger", 0, ""));
        assertFailure("Quantity must be at least 1");
        place(line(" ", 1, ""));
        assertFailure("Each line needs a menu item");
        interactor.execute(new PlaceOrderInputData("truck-1", Arrays.asList((OrderLineRequest) null)));
        assertFailure("Each line needs a menu item");
    }

    @Test
    void missingTruckIsRefused() {
        interactor.execute(new PlaceOrderInputData(" ", List.of(line("burger", 1, ""))));
        assertFailure("Log in");
        interactor.execute(null);
        assertFailure("Log in");
    }

    @Test
    void storageFailuresShowAnErrorAndSaveNothing() {
        menu.failReads();
        place(line("burger", 1, ""));
        assertFailure("Could not load the menu");

        setUp();
        orders.failNextSave();
        place(line("burger", 1, ""));
        assertFailure("Could not save the order");
        assertTrue(orders.findOpenOrders("truck-1").isEmpty());
    }

    @Test
    void hugeQuantityIsRefusedInsteadOfCrashing() {
        menu.with("gold", "Gold burger", Long.MAX_VALUE / 2);
        place(line("gold", 3, ""));
        assertFailure("too large");
    }

    private void place(OrderLineRequest... lines) {
        presenter.success = null;
        presenter.failure = null;
        interactor.execute(new PlaceOrderInputData("truck-1", Arrays.asList(lines)));
    }

    private void assertFailure(String expected) {
        assertNull(presenter.success);
        assertNotNull(presenter.failure);
        assertTrue(presenter.failure.contains(expected), presenter.failure);
        presenter.failure = null;
        assertEquals(0, orders.getSaveCount());
    }

    private static OrderLineRequest line(String id, int quantity, String note) {
        return new OrderLineRequest(id, quantity, note);
    }

    private static final class Recorder implements PlaceOrderOutputBoundary {
        private OrderData success;
        private String failure;

        @Override
        public void prepareSuccessView(PlaceOrderOutputData outputData) {
            success = outputData.getOrder();
        }

        @Override
        public void prepareFailView(String message) {
            failure = message;
        }
    }
}
