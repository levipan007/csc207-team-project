package use_case.ordering.finish_order;

import java.util.Objects;
import use_case.ordering.order.OrderData;

/** The order after the change was saved. */
public final class FinishOrderOutputData {
    private final OrderData order;

    public FinishOrderOutputData(OrderData order) {
        this.order = Objects.requireNonNull(order, "order");
    }

    public OrderData getOrder() { return order; }
}
