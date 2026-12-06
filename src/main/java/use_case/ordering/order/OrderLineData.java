package use_case.ordering.order;

import entity.OrderItem;
import java.util.Objects;

/** One line of an {@link OrderData}: the item as it was ordered. */
public final class OrderLineData {
    private final String menuItemId;
    private final String name;
    private final long unitPriceCents;
    private final int quantity;
    private final String note;

    public OrderLineData(OrderItem item) {
        Objects.requireNonNull(item, "item");
        this.menuItemId = item.getMenuItemId();
        this.name = item.getNameAtOrder();
        this.unitPriceCents = item.getUnitPriceCents();
        this.quantity = item.getQuantity();
        this.note = item.getNote();
    }

    public String getMenuItemId() { return menuItemId; }
    public String getName() { return name; }
    public long getUnitPriceCents() { return unitPriceCents; }
    public int getQuantity() { return quantity; }

    /** The cook's note, or an empty string. */
    public String getNote() { return note; }
}
