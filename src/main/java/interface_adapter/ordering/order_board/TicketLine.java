package interface_adapter.ordering.order_board;

import java.util.Objects;

/** One line of a ticket, with what the order screen needs to load it back into the cart for editing. */
public final class TicketLine {
    private final String menuItemId;
    private final String name;
    private final long unitPriceCents;
    private final int quantity;
    private final String note;

    public TicketLine(String menuItemId, String name, long unitPriceCents, int quantity, String note) {
        this.menuItemId = Objects.requireNonNull(menuItemId);
        this.name = Objects.requireNonNull(name);
        this.unitPriceCents = unitPriceCents;
        this.quantity = quantity;
        this.note = note == null ? "" : note;
    }

    public String getMenuItemId() { return menuItemId; }
    public String getName() { return name; }
    public long getUnitPriceCents() { return unitPriceCents; }
    public int getQuantity() { return quantity; }
    public String getNote() { return note; }
}
