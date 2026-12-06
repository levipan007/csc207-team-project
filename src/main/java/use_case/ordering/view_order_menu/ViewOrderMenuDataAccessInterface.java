package use_case.ordering.view_order_menu;

import entity.MenuItem;
import java.util.List;

/** Menu reading needed to show what can be ordered. */
public interface ViewOrderMenuDataAccessInterface {
    /** Every item on the truck's menu, including archived ones. */
    List<MenuItem> getAllForTruck(String truckId);
}
