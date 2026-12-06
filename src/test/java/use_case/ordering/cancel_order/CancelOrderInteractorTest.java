package use_case.ordering.cancel_order;

import entity.Order;
import entity.OrderItem;
import entity.OrderStatus;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import use_case.ordering.InMemoryOrderDataAccessObject;
import use_case.ordering.order.OrderData;
import java.time.Instant;
import java.util.List;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CancelOrderInteractorTest {
    private static final Instant PLACED = Instant.parse("2026-12-06T18:00:00Z");

    private InMemoryOrderDataAccessObject orders;
    private Recorder presenter;
    private CancelOrderInteractor interactor;

    @BeforeEach
    void setUp() {
        orders = new InMemoryOrderDataAccessObject();
        presenter = new Recorder();
        interactor = new CancelOrderInteractor(orders, presenter);
    }

    @Test
    void cancelsAPlacedOrder() {
        orders.save(order(OrderStatus.PLACED));
        interactor.execute(new CancelOrderInputData("truck-1", "o1"));
        assertNotNull(presenter.success);
        assertEquals("CANCELLED", presenter.success.getStatus());
        assertEquals(OrderStatus.CANCELLED, orders.findOrder("truck-1", "o1").orElseThrow().getStatus());
        assertTrue(orders.findOpenOrders("truck-1").isEmpty());
    }

    @Test
    void cancelsAnOrderBeingCooked() {
        orders.save(order(OrderStatus.IN_PROGRESS));
        interactor.execute(new CancelOrderInputData("truck-1", "o1"));
        assertNotNull(presenter.success);
    }

    @Test
    void readyAndFinishedOrdersCannotBeCancelled() {
        orders.save(order(OrderStatus.READY));
        final int saves = orders.getSaveCount();
        interactor.execute(new CancelOrderInputData("truck-1", "o1"));
        assertEquals("Order #5 is ready, so it can't be cancelled.", presenter.failure);
        assertEquals(saves, orders.getSaveCount());
        assertEquals(OrderStatus.READY, orders.findOrder("truck-1", "o1").orElseThrow().getStatus());
    }

    @Test
    void missingOrOtherTrucksOrderIsNotFound() {
        orders.save(order(OrderStatus.PLACED));
        interactor.execute(new CancelOrderInputData("truck-2", "o1"));
        assertEquals("That order was not found.", presenter.failure);
        interactor.execute(null);
        assertEquals("Choose an order to cancel.", presenter.failure);
    }

    @Test
    void saveFailureLeavesTheOrderOpen() {
        orders.save(order(OrderStatus.PLACED));
        orders.failNextSave();
        interactor.execute(new CancelOrderInputData("truck-1", "o1"));
        assertNull(presenter.success);
        assertTrue(presenter.failure.contains("Could not cancel"));
        assertEquals(OrderStatus.PLACED, orders.findOrder("truck-1", "o1").orElseThrow().getStatus());
    }

    private static Order order(OrderStatus status) {
        final Order order = new Order("o1", "truck-1", 5, List.of(new OrderItem("pop", "Pop", 250, 1, "")), PLACED);
        if (status != OrderStatus.PLACED) {
            order.startCooking();
        }
        if (status == OrderStatus.READY) {
            order.markReady(PLACED.plusSeconds(60));
        }
        return order;
    }

    private static final class Recorder implements CancelOrderOutputBoundary {
        private OrderData success;
        private String failure;

        @Override
        public void prepareSuccessView(CancelOrderOutputData outputData) {
            success = outputData.getOrder();
        }

        @Override
        public void prepareFailView(String message) {
            failure = message;
        }
    }
}
