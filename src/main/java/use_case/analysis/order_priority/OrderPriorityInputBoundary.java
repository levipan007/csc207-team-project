package use_case.analysis.order_priority;

/** Input boundary for the order priority use case. */
public interface OrderPriorityInputBoundary {
    void execute(OrderPriorityInputData inputData);
}
