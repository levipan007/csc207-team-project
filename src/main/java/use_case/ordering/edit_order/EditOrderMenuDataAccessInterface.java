package use_case.ordering.edit_order;

import entity.MenuItem;

/** Menu reading needed to check items added while editing. */
public interface EditOrderMenuDataAccessInterface {
    /** Returns the matching item, or null if it does not exist. */
    MenuItem get(String itemId);
}
