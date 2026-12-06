package use_case.ordering.view_open_orders;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import use_case.ordering.order.OrderData;

/** The open orders, and the number the next new order will get. */
public final class ViewOpenOrdersOutputData {
    private final List<OrderData> orders;
    private final int nextOrderNumber;

    public ViewOpenOrdersOutputData(List<OrderData> orders, int nextOrderNumber) {
        this.orders = Collections.unmodifiableList(new ArrayList<>(orders));
        this.nextOrderNumber = nextOrderNumber;
    }

    public List<OrderData> getOrders() { return orders; }
    public int getNextOrderNumber() { return nextOrderNumber; }
}
