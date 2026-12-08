package use_case.analysis.order_priority;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** The cooking queue sent to the presenter. */
public final class OrderPriorityOutputData {
    private final List<PrioritizedOrder> orders;

    public OrderPriorityOutputData(List<PrioritizedOrder> orders) {
        // Keep a read-only copy so the queue can't change after it is sent.
        this.orders = Collections.unmodifiableList(new ArrayList<>(orders));
    }

    /** Orders still to cook, rank 1 first. Empty when there is nothing to cook. */
    public List<PrioritizedOrder> getOrders() { return orders; }
}
