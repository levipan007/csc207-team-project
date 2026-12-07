package use_case.ordering.mark_ready;

/** The operation exposed to the controller. */
public interface MarkReadyInputBoundary {
    void execute(MarkReadyInputData inputData);
}
