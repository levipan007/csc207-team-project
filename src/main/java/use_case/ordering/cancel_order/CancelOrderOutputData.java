package use_case.ordering.cancel_order;

import java.util.Objects;
import use_case.ordering.order.OrderData;

/** The cancelled order. */
public final class CancelOrderOutputData {
    private final OrderData order;

    public CancelOrderOutputData(OrderData order) {
        this.order = Objects.requireNonNull(order, "order");
    }

    public OrderData getOrder() { return order; }
}
