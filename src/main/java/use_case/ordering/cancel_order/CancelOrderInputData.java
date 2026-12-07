package use_case.ordering.cancel_order;

/** The order to cancel. */
public final class CancelOrderInputData {
    private final String truckId;
    private final String orderId;

    public CancelOrderInputData(String truckId, String orderId) {
        this.truckId = truckId;
        this.orderId = orderId;
    }

    public String getTruckId() { return truckId; }
    public String getOrderId() { return orderId; }
}
