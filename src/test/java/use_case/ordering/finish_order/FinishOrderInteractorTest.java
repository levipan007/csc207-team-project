package use_case.ordering.finish_order;

import entity.CompletedSale;
import entity.OrderStatus;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import use_case.ordering.InMemoryOrderDataAccessObject;
import use_case.ordering.order.OrderData;
import use_case.shared.DataAccessException;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.LinkedHashMap;
import java.util.Map;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static use_case.ordering.OrderFixtures.PLACED_AT;
import static use_case.ordering.OrderFixtures.orderIn;

class FinishOrderInteractorTest {
    private static final Instant NOW = PLACED_AT.plusSeconds(900);

    private InMemoryOrderDataAccessObject orders;
    private FakeSales sales;
    private Recorder presenter;
    private FinishOrderInteractor interactor;

    @BeforeEach
    void setUp() {
        orders = new InMemoryOrderDataAccessObject();
        sales = new FakeSales();
        presenter = new Recorder();
        interactor = new FinishOrderInteractor(orders, sales, presenter, Clock.fixed(NOW, ZoneOffset.UTC));
    }

    @Test
    void readyOrderIsCompletedAndRecordedAsASale() {
        orders.save(orderIn(OrderStatus.READY));
        interactor.execute(new FinishOrderInputData("truck-1", "o1"));

        assertEquals("COMPLETED", presenter.success.getStatus());
        assertEquals(OrderStatus.COMPLETED, orders.findOrder("truck-1", "o1").orElseThrow().getStatus());
        final CompletedSale sale = sales.saved.get("o1");
        assertEquals("truck-1", sale.getTruckId());
        assertEquals(NOW, sale.getCompletedAt());
        assertEquals(2750, sale.totalCents());
        assertEquals(3, sale.totalUnits());
        assertTrue(orders.findOpenOrders("truck-1").isEmpty());
    }

    @ParameterizedTest
    @EnumSource(value = OrderStatus.class, names = {"PLACED", "IN_PROGRESS", "COMPLETED", "CANCELLED"})
    void onlyAReadyOrderCanBeFinishedAndNothingIsRecorded(OrderStatus status) {
        orders.save(orderIn(status));
        interactor.execute(new FinishOrderInputData("truck-1", "o1"));
        assertNull(presenter.success);
        assertTrue(presenter.failure.endsWith("so it can't be finished yet."), presenter.failure);
        assertTrue(sales.saved.isEmpty());
    }

    @Test
    void failedSaleSaveLeavesTheOrderReady() {
        orders.save(orderIn(OrderStatus.READY));
        sales.fail = true;
        interactor.execute(new FinishOrderInputData("truck-1", "o1"));
        assertTrue(presenter.failure.startsWith("Could not record the sale."));
        assertEquals(OrderStatus.READY, orders.findOrder("truck-1", "o1").orElseThrow().getStatus());
    }

    @Test
    void retryAfterAFailedOrderSaveDoesNotCountTheSaleTwice() {
        orders.save(orderIn(OrderStatus.READY));
        orders.failNextSave();
        interactor.execute(new FinishOrderInputData("truck-1", "o1"));
        assertTrue(presenter.failure.startsWith("The sale was recorded"));
        assertEquals(OrderStatus.READY, orders.findOrder("truck-1", "o1").orElseThrow().getStatus());

        interactor.execute(new FinishOrderInputData("truck-1", "o1"));

        assertEquals("COMPLETED", presenter.success.getStatus());
        assertEquals(1, sales.saved.size());
        assertEquals(2, sales.saveCalls);
    }

    @Test
    void missingOrderIsReported() {
        interactor.execute(new FinishOrderInputData("truck-1", "nope"));
        assertEquals("That order was not found.", presenter.failure);
        interactor.execute(null);
        assertEquals("Choose an order to finish.", presenter.failure);
    }

    private static final class FakeSales implements FinishOrderSalesDataAccessInterface {
        private final Map<String, CompletedSale> saved = new LinkedHashMap<>();
        private boolean fail;
        private int saveCalls;

        @Override
        public void saveSale(CompletedSale sale) {
            if (fail) {
                throw new DataAccessException("Cannot save completed-sales.json.");
            }
            saveCalls++;
            saved.put(sale.getId(), sale);
        }
    }

    private static final class Recorder implements FinishOrderOutputBoundary {
        private OrderData success;
        private String failure;

        @Override
        public void prepareSuccessView(FinishOrderOutputData outputData) {
            success = outputData.getOrder();
        }

        @Override
        public void prepareFailView(String message) {
            failure = message;
        }
    }
}
