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
    private final String imageReference;
    private final int prepTimeMinutes;

    public OrderMenuItemData(MenuItem item) {
        Objects.requireNonNull(item, "item");
        this.id = item.getId();
        this.name = item.getName();
        this.priceCents = item.getPriceCents();
        this.category = item.getCategory();
        this.available = item.isAvailable();
        this.imageReference = item.getImageReference() == null ? "" : item.getImageReference();
        this.prepTimeMinutes = item.getPrepTimeMinutes();
    }

    public String getId() { return id; }
    public String getName() { return name; }
    public long getPriceCents() { return priceCents; }
    public String getCategory() { return category; }

    /** False when the item is sold out. */
    public boolean isAvailable() { return available; }

    /** The item's local image file, or empty when it has none. */
    public String getImageReference() { return imageReference; }

    /** How long the item takes to make, as set on the Menu tab (0 when not set). */
    public int getPrepTimeMinutes() { return prepTimeMinutes; }
}
