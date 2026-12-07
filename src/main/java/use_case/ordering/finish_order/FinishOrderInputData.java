package use_case.ordering.finish_order;

/** The truck and the order to change. */
public final class FinishOrderInputData {
    private final String truckId;
    private final String orderId;

    public FinishOrderInputData(String truckId, String orderId) {
        this.truckId = truckId;
        this.orderId = orderId;
    }

    public String getTruckId() { return truckId; }
    public String getOrderId() { return orderId; }
}
