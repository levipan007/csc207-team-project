package interface_adapter.ordering;

/** One cart line as the screens send it: a menu item, how many, and an optional note. */
public final class OrderLineInput {
    private final String menuItemId;
    private final int quantity;
    private final String note;

    public OrderLineInput(String menuItemId, int quantity, String note) {
        this.menuItemId = menuItemId;
        this.quantity = quantity;
        this.note = note == null ? "" : note;
    }

    public String getMenuItemId() { return menuItemId; }
    public int getQuantity() { return quantity; }
    public String getNote() { return note; }
}
