package use_case.ordering.start_cooking;

import java.util.Objects;
import use_case.ordering.order.OrderData;

/** The order after the change was saved. */
public final class StartCookingOutputData {
    private final OrderData order;

    public StartCookingOutputData(OrderData order) {
        this.order = Objects.requireNonNull(order, "order");
    }

    public OrderData getOrder() { return order; }
}
