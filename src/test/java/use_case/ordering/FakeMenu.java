package use_case.ordering;

import entity.MenuItem;
import use_case.ordering.edit_order.EditOrderMenuDataAccessInterface;
import use_case.ordering.place_order.PlaceOrderMenuDataAccessInterface;
import use_case.shared.DataAccessException;
import java.util.HashMap;
import java.util.Map;

/** Menu storage for the ordering tests. */
public final class FakeMenu implements PlaceOrderMenuDataAccessInterface,
        EditOrderMenuDataAccessInterface {
    private final Map<String, MenuItem> items = new HashMap<>();
    private boolean failReads;

    @Override
    public MenuItem get(String itemId) {
        if (failReads) {
            throw new DataAccessException("Cannot read menu.json.");
        }
        return items.get(itemId);
    }

    /** Adds an available item on truck-1. */
    public FakeMenu with(String id, String name, long priceCents) {
        return with(new MenuItem(id, "truck-1", name, "", priceCents, "", true, false));
    }

    public FakeMenu with(MenuItem item) {
        items.put(item.getId(), item);
        return this;
    }

    public void failReads() {
        failReads = true;
    }
}
