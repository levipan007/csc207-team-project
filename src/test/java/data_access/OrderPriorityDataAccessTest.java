package data_access;

import static org.junit.jupiter.api.Assertions.assertEquals;

import entity.Order;
import entity.OrderItem;
import java.nio.file.Path;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import use_case.analysis.order_priority.OrderPriorityDataAccessInterface;

/** The shared order storage also serves order priority, with no adapter class in between. */
class OrderPriorityDataAccessTest {
    private static final Instant PLACED_AT = Instant.parse("2026-12-07T17:00:00Z");

    @TempDir
    Path directory;

    @Test
    void orderPriorityGetsOnlyThisTrucksOpenOrders() {
        final JsonOrderDataAccessObject store = new JsonOrderDataAccessObject(directory);
        store.save(order("placed", "truck-1", 1));
        final Order cooking = order("cooking", "truck-1", 2);
        cooking.startCooking();
        store.save(cooking);
        final Order finished = order("finished", "truck-1", 3);
        finished.startCooking();
        finished.markReady(PLACED_AT.plusSeconds(60));
        finished.complete(PLACED_AT.plusSeconds(120));
        store.save(finished);
        store.save(order("other-truck", "truck-2", 1));

        final OrderPriorityDataAccessInterface orderPriority = store;

        assertEquals(List.of("placed", "cooking"), ids(orderPriority.findOpenOrders("truck-1")));
    }

    private static Order order(String id, String truckId, int number) {
        return new Order(id, truckId, number, List.of(new OrderItem("burger", "Burger", 1250, 1, "")), PLACED_AT);
    }

    private static List<String> ids(List<Order> orders) {
        final List<String> ids = new ArrayList<>();
        for (Order order : orders) {
            ids.add(order.getId());
        }
        return ids;
    }
}
