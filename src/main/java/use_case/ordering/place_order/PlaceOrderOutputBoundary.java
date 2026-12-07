package use_case.ordering.place_order;

/** Results delivered to the Place order presenter. */
public interface PlaceOrderOutputBoundary {
    void prepareSuccessView(PlaceOrderOutputData outputData);

    void prepareFailView(String message);
}
