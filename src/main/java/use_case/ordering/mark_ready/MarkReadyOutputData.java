package use_case.ordering.mark_ready;

import java.util.Objects;
import use_case.ordering.order.OrderData;

/** The order after the change was saved. */
public final class MarkReadyOutputData {
    private final OrderData order;

    public MarkReadyOutputData(OrderData order) {
        this.order = Objects.requireNonNull(order, "order");
    }

    public OrderData getOrder() { return order; }
}
