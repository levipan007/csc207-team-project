package use_case.ordering.start_cooking;

import entity.OrderStatus;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import use_case.ordering.InMemoryOrderDataAccessObject;
import use_case.ordering.order.OrderData;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static use_case.ordering.OrderFixtures.orderIn;

class StartCookingInteractorTest {
    private InMemoryOrderDataAccessObject orders;
    private Recorder presenter;
    private StartCookingInteractor interactor;

    @BeforeEach
    void setUp() {
        orders = new InMemoryOrderDataAccessObject();
        presenter = new Recorder();
        interactor = new StartCookingInteractor(orders, presenter);
    }

    @Test
    void placedOrderStartsCooking() {
        orders.save(orderIn(OrderStatus.PLACED));
        interactor.execute(new StartCookingInputData("truck-1", "o1"));
        assertEquals("IN_PROGRESS", presenter.success.getStatus());
        assertEquals(OrderStatus.IN_PROGRESS, orders.findOrder("truck-1", "o1").orElseThrow().getStatus());
    }

    @ParameterizedTest
    @EnumSource(value = OrderStatus.class, names = {"IN_PROGRESS", "READY", "COMPLETED", "CANCELLED"})
    void onlyAPlacedOrderCanStart(OrderStatus status) {
        orders.save(orderIn(status));
        final int saves = orders.getSaveCount();
        interactor.execute(new StartCookingInputData("truck-1", "o1"));
        assertNull(presenter.success);
        assertTrue(presenter.failure.endsWith("so cooking can't start."), presenter.failure);
        assertEquals(saves, orders.getSaveCount());
    }

    @Test
    void missingOrderAndStorageFailuresAreReported() {
        interactor.execute(new StartCookingInputData("truck-1", "o1"));
        assertEquals("That order was not found.", presenter.failure);
        interactor.execute(null);
        assertEquals("Choose an order to start cooking.", presenter.failure);

        orders.save(orderIn(OrderStatus.PLACED));
        orders.failNextSave();
        interactor.execute(new StartCookingInputData("truck-1", "o1"));
        assertEquals("Could not save the order. Please try again.", presenter.failure);
        assertEquals(OrderStatus.PLACED, orders.findOrder("truck-1", "o1").orElseThrow().getStatus());
    }

    private static final class Recorder implements StartCookingOutputBoundary {
        private OrderData success;
        private String failure;

        @Override
        public void prepareSuccessView(StartCookingOutputData outputData) {
            assertNotNull(outputData.getOrder());
            success = outputData.getOrder();
        }

        @Override
        public void prepareFailView(String message) {
            failure = message;
        }
    }
}
