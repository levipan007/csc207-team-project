package interface_adapter.analysis.order_priority;

import interface_adapter.session.CurrentSession;
import use_case.analysis.order_priority.OrderPriorityInputBoundary;
import use_case.analysis.order_priority.OrderPriorityInputData;

/** Asks the order priority use case to rank the logged-in truck's open orders. */
public final class OrderPriorityController {
    private final OrderPriorityInputBoundary interactor;
    private final CurrentSession session;

    public OrderPriorityController(OrderPriorityInputBoundary interactor, CurrentSession session) {
        this.interactor = interactor;
        this.session = session;
    }

    /** Ranks the open orders of the truck that is logged in. */
    public void execute() {
        interactor.execute(new OrderPriorityInputData(session.getTruckId()));
    }
}
