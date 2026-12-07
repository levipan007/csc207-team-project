package use_case.ordering.view_open_orders;

/** The truck whose open orders to show. */
public final class ViewOpenOrdersInputData {
    private final String truckId;

    public ViewOpenOrdersInputData(String truckId) {
        this.truckId = truckId;
    }

    public String getTruckId() { return truckId; }
}
