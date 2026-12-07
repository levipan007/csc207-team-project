package use_case.ordering.cancel_order;

import entity.Order;
import java.util.Optional;

/** Order storage needed to cancel an order. */
public interface CancelOrderDataAccessInterface {
    /** The truck's order with this ID; empty if there is none or it belongs to another truck. */
    Optional<Order> findOrder(String truckId, String orderId);

    /** Replaces the saved order; a failure must leave it unchanged. */
    void save(Order order);
}
