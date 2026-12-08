package use_case.analysis.order_priority;

/** The truck whose open orders should be put in cooking order. */
public final class OrderPriorityInputData {
    private final String truckId;

    public OrderPriorityInputData(String truckId) {
        this.truckId = truckId;
    }

    public String getTruckId() { return truckId; }
}
