package use_case.ordering.start_cooking;

/** The truck and the order to change. */
public final class StartCookingInputData {
    private final String truckId;
    private final String orderId;

    public StartCookingInputData(String truckId, String orderId) {
        this.truckId = truckId;
        this.orderId = orderId;
    }

    public String getTruckId() { return truckId; }
    public String getOrderId() { return orderId; }
}
