package use_case.analysis.order_priority;

/** Output boundary for the order priority use case. */
public interface OrderPriorityOutputBoundary {
    /** Shows each order's place in the cooking queue. */
    void prepareSuccessView(OrderPriorityOutputData outputData);

    /** Shows why the orders could not be ranked. */
    void prepareFailView(String errorMessage);
}
