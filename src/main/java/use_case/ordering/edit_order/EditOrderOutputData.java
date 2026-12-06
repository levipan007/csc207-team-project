package use_case.ordering.edit_order;

import java.util.Objects;
import use_case.ordering.order.OrderData;

/** The order after the edit was saved. */
public final class EditOrderOutputData {
    private final OrderData order;

    public EditOrderOutputData(OrderData order) {
        this.order = Objects.requireNonNull(order, "order");
    }

    public OrderData getOrder() { return order; }
}
