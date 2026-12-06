package use_case.ordering.view_order_menu;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** The items to show on the new-order screen, sold-out ones included. */
public final class ViewOrderMenuOutputData {
    private final List<OrderMenuItemData> items;

    public ViewOrderMenuOutputData(List<OrderMenuItemData> items) {
        this.items = Collections.unmodifiableList(new ArrayList<>(items));
    }

    public List<OrderMenuItemData> getItems() { return items; }
}
