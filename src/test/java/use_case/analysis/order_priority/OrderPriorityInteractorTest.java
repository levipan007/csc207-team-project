package use_case.analysis.order_priority;

import entity.Order;
import entity.OrderItem;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import org.junit.jupiter.api.Test;
import use_case.shared.DataAccessException;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class OrderPriorityInteractorTest {
    private static final Instant NOON = Instant.parse("2026-12-07T17:00:00Z");

    @Test
    void missingOrBlankTruckGivesAFailViewWithoutLoadingOrders() {
        for (String truckId : new String[] {null, "", "   "}) {
            int[] daoCalls = {0};
            OrderPriorityDataAccessInterface countingStorage = id -> {
                daoCalls[0]++;
                return Collections.emptyList();
            };
            RecordingPresenter presenter = new RecordingPresenter();

            new OrderPriorityInteractor(countingStorage, presenter).execute(new OrderPriorityInputData(truckId));

            assertEquals("Log in to a truck to see which order to cook next.", presenter.error);
            assertNull(presenter.output);
            assertEquals(0, daoCalls[0]);
        }
    }

    @Test
    void storageFailureIsShownAsTheFailView() {
        OrderPriorityDataAccessInterface brokenStorage = id -> {
            throw new DataAccessException("Could not read the orders.");
        };
        RecordingPresenter presenter = new RecordingPresenter();

        new OrderPriorityInteractor(brokenStorage, presenter).execute(new OrderPriorityInputData("truck-1"));

        assertEquals("Could not read the orders.", presenter.error);
        assertNull(presenter.output);
    }

    @Test
    void noOpenOrdersGivesAnEmptyQueue() {
        RecordingPresenter presenter = run(Collections.emptyList());

        assertNull(presenter.error);
        assertTrue(presenter.output.getOrders().isEmpty());
    }

    @Test
    void ordersAlreadyCookingComeBeforeOlderPlacedOrders() {
        Order olderPlaced = placed("older-placed", 1, NOON);
        Order cooking = cooking("cooking", 2, NOON.plusSeconds(300));

        RecordingPresenter presenter = run(List.of(olderPlaced, cooking));

        assertEquals(List.of("cooking", "older-placed"), ids(presenter.output));
        assertTrue(presenter.output.getOrders().get(0).isAlreadyCooking());
        assertFalse(presenter.output.getOrders().get(1).isAlreadyCooking());
    }

    @Test
    void placedOrdersAreRankedLongestWaitingFirst() {
        Order newest = placed("newest", 1, NOON.plusSeconds(600));
        Order oldest = placed("oldest", 2, NOON);
        Order middle = placed("middle", 3, NOON.plusSeconds(300));

        RecordingPresenter presenter = run(List.of(newest, oldest, middle));

        assertEquals(List.of("oldest", "middle", "newest"), ids(presenter.output));
    }

    @Test
    void ordersPlacedAtTheSameMomentGoByLowerOrderNumber() {
        Order seven = placed("seven", 7, NOON);
        Order three = placed("three", 3, NOON);

        RecordingPresenter presenter = run(List.of(seven, three));

        assertEquals(List.of("three", "seven"), ids(presenter.output));
    }

    @Test
    void readyOrdersAreLeftOutAndRanksCountUpFromOne() {
        Order ready = cooking("ready", 1, NOON);
        ready.markReady(NOON.plusSeconds(120));
        Order cooking = cooking("cooking", 2, NOON.plusSeconds(60));
        Order placed = placed("placed", 3, NOON.plusSeconds(90));

        RecordingPresenter presenter = run(List.of(ready, cooking, placed));

        List<PrioritizedOrder> queue = presenter.output.getOrders();
        assertEquals(2, queue.size());
        assertEquals("cooking", queue.get(0).getOrderId());
        assertEquals(2, queue.get(0).getOrderNumber());
        assertEquals(1, queue.get(0).getRank());
        assertEquals("placed", queue.get(1).getOrderId());
        assertEquals(3, queue.get(1).getOrderNumber());
        assertEquals(2, queue.get(1).getRank());
    }

    @Test
    void askedForTheRequestedTruckAndTheQueueCannotBeChanged() {
        List<String> askedFor = new ArrayList<>();
        OrderPriorityDataAccessInterface storage = id -> {
            askedFor.add(id);
            return List.of(placed("only", 1, NOON));
        };
        RecordingPresenter presenter = new RecordingPresenter();

        new OrderPriorityInteractor(storage, presenter).execute(new OrderPriorityInputData("truck-7"));

        assertEquals(List.of("truck-7"), askedFor);
        assertThrows(UnsupportedOperationException.class, () -> presenter.output.getOrders().clear());
    }

    private static RecordingPresenter run(List<Order> openOrders) {
        RecordingPresenter presenter = new RecordingPresenter();
        new OrderPriorityInteractor(id -> openOrders, presenter).execute(new OrderPriorityInputData("truck-1"));
        return presenter;
    }

    private static Order placed(String id, int number, Instant placedAt) {
        return new Order(id, "truck-1", number, List.of(new OrderItem("taco", "Taco", 500, 1, "")), placedAt);
    }

    private static Order cooking(String id, int number, Instant placedAt) {
        Order order = placed(id, number, placedAt);
        order.startCooking();
        return order;
    }

    private static List<String> ids(OrderPriorityOutputData output) {
        List<String> ids = new ArrayList<>();
        for (PrioritizedOrder order : output.getOrders()) {
            ids.add(order.getOrderId());
        }
        return ids;
    }

    /** Remembers what the interactor sent, so tests can check it. */
    private static final class RecordingPresenter implements OrderPriorityOutputBoundary {
        private OrderPriorityOutputData output;
        private String error;

        @Override
        public void prepareSuccessView(OrderPriorityOutputData outputData) {
            output = outputData;
        }

        @Override
        public void prepareFailView(String errorMessage) {
            error = errorMessage;
        }
    }
}
