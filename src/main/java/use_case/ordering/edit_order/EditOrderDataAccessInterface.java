package use_case.ordering.edit_order;

import entity.Order;
import java.util.Optional;

/** Order storage needed to edit an order. */
public interface EditOrderDataAccessInterface {
    /** The truck's order with this ID; empty if there is none or it belongs to another truck. */
    Optional<Order> findOrder(String truckId, String orderId);

    /** Replaces the saved order; a failure must leave it unchanged. */
    void save(Order order);
}
