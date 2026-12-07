package use_case.ordering.start_cooking;

/** The operation exposed to the controller. */
public interface StartCookingInputBoundary {
    void execute(StartCookingInputData inputData);
}
