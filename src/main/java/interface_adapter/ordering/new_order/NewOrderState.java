package interface_adapter.ordering.new_order;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** Display data for the new-order screen: the menu tiles, the last result, and the next order number. */
public final class NewOrderState {
    private List<MenuOption> options = Collections.emptyList();
    private String message = "";
    private boolean error;
    private int placedCount;
    private int lastOrderNumber;
    private int nextOrderNumber;

    public List<MenuOption> getOptions() { return options; }
    public String getMessage() { return message; }
    public boolean isError() { return error; }

    /** Goes up by one each time an order is placed or an edit is saved, so the screen knows to clear its cart. */
    public int getPlacedCount() { return placedCount; }

    /** The number of the last order placed or edited, or 0 if none yet. */
    public int getLastOrderNumber() { return lastOrderNumber; }

    /** The number the next new order will get, or 0 if not known yet. */
    public int getNextOrderNumber() { return nextOrderNumber; }

    public void setOptions(List<MenuOption> newOptions) {
        options = Collections.unmodifiableList(new ArrayList<>(newOptions));
    }

    public void setNextOrderNumber(int number) {
        nextOrderNumber = number;
    }

    public void placed(int orderNumber, String text) {
        lastOrderNumber = orderNumber;
        nextOrderNumber = Math.max(nextOrderNumber, orderNumber + 1);
        placedCount++;
        message = text;
        error = false;
    }

    /** An edited order was saved: clear the cart and leave edit mode, like after placing one. */
    public void edited(int orderNumber, String text) {
        lastOrderNumber = orderNumber;
        placedCount++;
        message = text;
        error = false;
    }

    public void fail(String text) {
        message = text;
        error = true;
    }

    public void clearMessage() {
        message = "";
        error = false;
    }
}
