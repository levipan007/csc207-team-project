package use_case.ordering.cancel_order;

/** Results delivered to the Cancel order presenter. */
public interface CancelOrderOutputBoundary {
    void prepareSuccessView(CancelOrderOutputData outputData);

    void prepareFailView(String message);
}
