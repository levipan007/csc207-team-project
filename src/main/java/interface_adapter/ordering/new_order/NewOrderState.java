package interface_adapter.ordering.new_order;

/** Display data for the new-order screen: the last result and whether to clear the cart. */
public final class NewOrderState {
    private String message = "";
    private boolean error;
    private int placedCount;
    private int lastOrderNumber;

    public String getMessage() { return message; }
    public boolean isError() { return error; }

    /** Goes up by one each time an order is placed, so the screen knows to clear its cart. */
    public int getPlacedCount() { return placedCount; }

    /** The number of the last order placed, or 0 if none yet. */
    public int getLastOrderNumber() { return lastOrderNumber; }

    public void placed(int orderNumber, String text) {
        lastOrderNumber = orderNumber;
        placedCount++;
        message = text;
        error = false;
    }

    /** An edited order was saved: clear the cart and leave edit mode, like after placing one. */
    public void edited(int orderNumber, String text) {
        placed(orderNumber, text);
    }

    public void fail(String text) {
        message = text;
        error = true;
    }
}
