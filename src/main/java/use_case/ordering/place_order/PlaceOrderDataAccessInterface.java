package use_case.ordering.place_order;

import entity.Order;
import java.time.Instant;

/** Order storage needed to place an order. */
public interface PlaceOrderDataAccessInterface {
    /** The number the truck's next order gets, counting only orders placed in [dayStart, dayEnd). */
    int nextOrderNumber(String truckId, Instant dayStart, Instant dayEnd);

    /** Saves the new order; a failure must leave the stored orders unchanged. */
    void save(Order order);
}
