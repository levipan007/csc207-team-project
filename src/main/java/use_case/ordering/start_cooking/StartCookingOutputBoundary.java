package use_case.ordering.start_cooking;

/** Results delivered to the presenter. */
public interface StartCookingOutputBoundary {
    void prepareSuccessView(StartCookingOutputData outputData);

    void prepareFailView(String message);
}
