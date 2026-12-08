package use_case.analysis.order_priority;

import entity.Order;
import java.util.List;

/** Data access needed by the order priority use case. */
public interface OrderPriorityDataAccessInterface {
    /** Returns the truck's placed, in-progress and ready orders. */
    List<Order> findOpenOrders(String truckId);
}
