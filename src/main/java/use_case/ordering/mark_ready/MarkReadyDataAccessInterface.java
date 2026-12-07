package use_case.ordering.mark_ready;

import entity.Order;
import java.util.Optional;

/** Order storage needed to mark an order ready. */
public interface MarkReadyDataAccessInterface {
    /** The truck's order with this ID; empty if there is none or it belongs to another truck. */
    Optional<Order> findOrder(String truckId, String orderId);

    /** Replaces the saved order; a failure must leave it unchanged. */
    void save(Order order);
}
