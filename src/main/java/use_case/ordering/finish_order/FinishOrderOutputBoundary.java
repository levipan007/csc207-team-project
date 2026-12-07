package use_case.ordering.finish_order;

/** Results delivered to the presenter. */
public interface FinishOrderOutputBoundary {
    void prepareSuccessView(FinishOrderOutputData outputData);

    void prepareFailView(String message);
}
