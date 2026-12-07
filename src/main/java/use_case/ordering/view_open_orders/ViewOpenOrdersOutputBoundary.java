package use_case.ordering.view_open_orders;

/** Results delivered to the View open orders presenter. */
public interface ViewOpenOrdersOutputBoundary {
    void prepareSuccessView(ViewOpenOrdersOutputData outputData);

    void prepareFailView(String message);
}
