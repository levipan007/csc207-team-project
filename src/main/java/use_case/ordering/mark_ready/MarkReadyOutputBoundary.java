package use_case.ordering.mark_ready;

/** Results delivered to the presenter. */
public interface MarkReadyOutputBoundary {
    void prepareSuccessView(MarkReadyOutputData outputData);

    void prepareFailView(String message);
}
