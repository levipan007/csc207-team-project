package use_case.ordering.place_order;

import entity.Order;

/** Order storage needed to place an order. */
public interface PlaceOrderDataAccessInterface {
    /** The number the truck's next order gets. */
    int nextOrderNumber(String truckId);

    /** Saves the new order; a failure must leave the stored orders unchanged. */
    void save(Order order);
}
