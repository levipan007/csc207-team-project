package use_case.ordering.order;

/** One line the owner asked for: a menu item, how many, and an optional note. */
public final class OrderLineRequest {
    private final String menuItemId;
    private final int quantity;
    private final String note;

    public OrderLineRequest(String menuItemId, int quantity, String note) {
        this.menuItemId = menuItemId;
        this.quantity = quantity;
        this.note = note == null ? "" : note.trim();
    }

    public String getMenuItemId() { return menuItemId; }
    public int getQuantity() { return quantity; }
    public String getNote() { return note; }
}
