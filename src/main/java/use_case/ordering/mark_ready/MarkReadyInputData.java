package use_case.ordering.mark_ready;

/** The truck and the order to change. */
public final class MarkReadyInputData {
    private final String truckId;
    private final String orderId;

    public MarkReadyInputData(String truckId, String orderId) {
        this.truckId = truckId;
        this.orderId = orderId;
    }

    public String getTruckId() { return truckId; }
    public String getOrderId() { return orderId; }
}
