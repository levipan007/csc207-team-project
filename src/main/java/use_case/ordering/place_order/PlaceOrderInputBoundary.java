package use_case.ordering.place_order;

/** The operation exposed to the Place order controller. */
public interface PlaceOrderInputBoundary {
    void execute(PlaceOrderInputData inputData);
}
