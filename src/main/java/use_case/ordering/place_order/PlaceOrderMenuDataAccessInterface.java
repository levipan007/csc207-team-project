package use_case.ordering.place_order;

import entity.MenuItem;

/** Menu reading needed to check each item when an order is placed. */
public interface PlaceOrderMenuDataAccessInterface {
    /** Returns the matching item, or null if it does not exist. */
    MenuItem get(String itemId);
}
