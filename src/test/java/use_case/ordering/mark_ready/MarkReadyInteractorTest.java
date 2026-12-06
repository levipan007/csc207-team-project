package use_case.ordering.mark_ready;

import entity.Order;
import entity.OrderStatus;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import use_case.ordering.InMemoryOrderDataAccessObject;
import use_case.ordering.order.OrderData;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static use_case.ordering.OrderFixtures.PLACED_AT;
import static use_case.ordering.OrderFixtures.orderIn;

class MarkReadyInteractorTest {
    private static final Instant NOW = PLACED_AT.plusSeconds(600);

    private InMemoryOrderDataAccessObject orders;
    private List<Integer> announced;
    private Recorder presenter;

    @BeforeEach
    void setUp() {
        orders = new InMemoryOrderDataAccessObject();
        announced = new ArrayList<>();
        presenter = new Recorder();
    }

    @Test
    void inProgressOrderBecomesReadyAndIsAnnouncedAfterSaving() {
        orders.save(orderIn(OrderStatus.IN_PROGRESS));
        final OrderStatus[] statusWhenAnnounced = new OrderStatus[1];
        interactor(number -> {
            announced.add(number);
            statusWhenAnnounced[0] = orders.findOrder("truck-1", "o1").orElseThrow().getStatus();
        }).execute(new MarkReadyInputData("truck-1", "o1"));

        assertEquals("READY", presenter.success.getStatus());
        assertEquals(List.of(5), announced);
        assertEquals(OrderStatus.READY, statusWhenAnnounced[0]);
        final Order saved = orders.findOrder("truck-1", "o1").orElseThrow();
        assertEquals(NOW, saved.getReadyAt());
    }

    @Test
    void aBrokenAnnouncerDoesNotStopTheOrderBeingReady() {
        orders.save(orderIn(OrderStatus.IN_PROGRESS));
        interactor(number -> {
            throw new IllegalStateException("No audio device.");
        }).execute(new MarkReadyInputData("truck-1", "o1"));

        assertNotNull(presenter.success);
        assertEquals(OrderStatus.READY, orders.findOrder("truck-1", "o1").orElseThrow().getStatus());
    }

    @ParameterizedTest
    @EnumSource(value = OrderStatus.class, names = {"PLACED", "READY", "COMPLETED", "CANCELLED"})
    void onlyAnInProgressOrderCanBeMarkedReady(OrderStatus status) {
        orders.save(orderIn(status));
        interactor(announced::add).execute(new MarkReadyInputData("truck-1", "o1"));
        assertNull(presenter.success);
        assertTrue(presenter.failure.endsWith("so it can't be marked ready."), presenter.failure);
        assertTrue(announced.isEmpty());
    }

    @Test
    void failedSaveIsNotAnnounced() {
        orders.save(orderIn(OrderStatus.IN_PROGRESS));
        orders.failNextSave();
        interactor(announced::add).execute(new MarkReadyInputData("truck-1", "o1"));
        assertEquals("Could not save the order. Please try again.", presenter.failure);
        assertTrue(announced.isEmpty());
        assertEquals(OrderStatus.IN_PROGRESS, orders.findOrder("truck-1", "o1").orElseThrow().getStatus());
    }

    @Test
    void anotherTrucksOrderIsNotFound() {
        orders.save(orderIn(OrderStatus.IN_PROGRESS));
        interactor(announced::add).execute(new MarkReadyInputData("truck-2", "o1"));
        assertEquals("That order was not found.", presenter.failure);
        assertTrue(announced.isEmpty());
    }

    private MarkReadyInteractor interactor(OrderAnnouncer announcer) {
        return new MarkReadyInteractor(orders, announcer, presenter, Clock.fixed(NOW, ZoneOffset.UTC));
    }

    private static final class Recorder implements MarkReadyOutputBoundary {
        private OrderData success;
        private String failure;

        @Override
        public void prepareSuccessView(MarkReadyOutputData outputData) {
            success = outputData.getOrder();
        }

        @Override
        public void prepareFailView(String message) {
            failure = message;
        }
    }
}
