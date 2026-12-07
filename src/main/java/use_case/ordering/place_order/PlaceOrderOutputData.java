package use_case.ordering.place_order;

import java.util.Objects;
import use_case.ordering.order.OrderData;

/** The order that was placed. */
public final class PlaceOrderOutputData {
    private final OrderData order;

    public PlaceOrderOutputData(OrderData order) {
        this.order = Objects.requireNonNull(order, "order");
    }

    public OrderData getOrder() { return order; }
}
