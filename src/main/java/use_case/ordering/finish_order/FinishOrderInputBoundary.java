package use_case.ordering.finish_order;

/** The operation exposed to the controller. */
public interface FinishOrderInputBoundary {
    void execute(FinishOrderInputData inputData);
}
