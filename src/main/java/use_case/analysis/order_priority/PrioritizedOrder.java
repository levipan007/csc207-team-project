package use_case.analysis.order_priority;

/** One order's place in the cooking queue: rank 1 should be cooked first. */
public final class PrioritizedOrder {
    private final String orderId;
    private final int orderNumber;
    private final int rank;
    private final boolean alreadyCooking;

    public PrioritizedOrder(String orderId, int orderNumber, int rank, boolean alreadyCooking) {
        this.orderId = orderId;
        this.orderNumber = orderNumber;
        this.rank = rank;
        this.alreadyCooking = alreadyCooking;
    }

    public String getOrderId() { return orderId; }
    public int getOrderNumber() { return orderNumber; }
    public int getRank() { return rank; }
    /** True if the order is already being cooked, which is why it comes first. */
    public boolean isAlreadyCooking() { return alreadyCooking; }
}
