package use_case.ordering.cancel_order;

/** The operation exposed to the Cancel order controller. */
public interface CancelOrderInputBoundary {
    void execute(CancelOrderInputData inputData);
}
