package use_case.ordering.view_order_menu;

import entity.MenuItem;
import java.util.Objects;

/** One item the owner can tap when taking an order. */
public final class OrderMenuItemData {
    private final String id;
    private final String name;
    private final long priceCents;
    private final String category;
    private final boolean available;

    public OrderMenuItemData(MenuItem item) {
        Objects.requireNonNull(item, "item");
        this.id = item.getId();
        this.name = item.getName();
        this.priceCents = item.getPriceCents();
        this.category = item.getCategory();
        this.available = item.isAvailable();
    }

    public String getId() { return id; }
    public String getName() { return name; }
    public long getPriceCents() { return priceCents; }
    public String getCategory() { return category; }

    /** False when the item is sold out. */
    public boolean isAvailable() { return available; }
}
