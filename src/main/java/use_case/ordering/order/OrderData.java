package use_case.ordering.order;

import entity.Order;
import entity.OrderItem;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

/** A snapshot of an order for presenters, so they never hold the entity itself. */
public final class OrderData {
    private final String id;
    private final int orderNumber;
    private final String status;
    private final Instant createdAt;
    private final long totalCents;
    private final List<OrderLineData> lines;

    public OrderData(Order order) {
        Objects.requireNonNull(order, "order");
        this.id = order.getId();
        this.orderNumber = order.getOrderNumber();
        this.status = order.getStatus().name();
        this.createdAt = order.getCreatedAt();
        this.totalCents = order.totalCents();
        final List<OrderLineData> copied = new ArrayList<>();
        for (OrderItem item : order.getItems()) {
            copied.add(new OrderLineData(item));
        }
        this.lines = Collections.unmodifiableList(copied);
    }

    public String getId() { return id; }
    public int getOrderNumber() { return orderNumber; }

    /** The status name: PLACED, IN_PROGRESS, READY, COMPLETED or CANCELLED. */
    public String getStatus() { return status; }
    public Instant getCreatedAt() { return createdAt; }
    public long getTotalCents() { return totalCents; }
    public List<OrderLineData> getLines() { return lines; }
}
