package use_case.ordering.view_open_orders;

import entity.Order;
import java.time.Instant;
import java.util.List;

/** Order storage needed to show the open orders. */
public interface ViewOpenOrdersDataAccessInterface {
    /** The truck's placed, in-progress and ready orders, oldest number first. */
    List<Order> findOpenOrders(String truckId);

    /** The number the truck's next order gets, counting only orders placed in [dayStart, dayEnd). */
    int nextOrderNumber(String truckId, Instant dayStart, Instant dayEnd);
}
