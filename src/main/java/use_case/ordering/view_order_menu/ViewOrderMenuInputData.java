package use_case.ordering.view_order_menu;

/** The truck whose menu to show. */
public final class ViewOrderMenuInputData {
    private final String truckId;

    public ViewOrderMenuInputData(String truckId) {
        this.truckId = truckId;
    }

    public String getTruckId() { return truckId; }
}
