package use_case.ordering;

import entity.Order;
import entity.OrderItem;
import entity.OrderStatus;
import java.time.Instant;
import java.util.List;

/** Orders in each status, for the lifecycle use-case tests. */
public final class OrderFixtures {
    public static final Instant PLACED_AT = Instant.parse("2026-12-06T18:00:00Z");

    private OrderFixtures() {
    }

    /** Order #5 on truck-1, ID "o1": 2 burgers at $12.50 and a pop at $2.50. */
    public static Order orderIn(OrderStatus status) {
        final Order order = new Order("o1", "truck-1", 5, List.of(
                new OrderItem("burger", "Burger", 1250, 2, ""),
                new OrderItem("pop", "Pop", 250, 1, "")), PLACED_AT);
        if (status == OrderStatus.CANCELLED) {
            order.cancel();
            return order;
        }
        if (status != OrderStatus.PLACED) {
            order.startCooking();
        }
        if (status == OrderStatus.READY || status == OrderStatus.COMPLETED) {
            order.markReady(PLACED_AT.plusSeconds(300));
        }
        if (status == OrderStatus.COMPLETED) {
            order.complete(PLACED_AT.plusSeconds(400));
        }
        return order;
    }
}
