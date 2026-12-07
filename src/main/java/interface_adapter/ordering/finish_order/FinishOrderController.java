package interface_adapter.ordering.finish_order;

import interface_adapter.session.CurrentSession;
import java.util.Objects;
import use_case.ordering.finish_order.FinishOrderInputBoundary;
import use_case.ordering.finish_order.FinishOrderInputData;

/** Starts the use case for the truck in the current session. */
public final class FinishOrderController {
    private final FinishOrderInputBoundary inputBoundary;
    private final CurrentSession session;

    public FinishOrderController(FinishOrderInputBoundary inputBoundary, CurrentSession session) {
        this.inputBoundary = Objects.requireNonNull(inputBoundary);
        this.session = Objects.requireNonNull(session);
    }

    public void execute(String orderId) {
        inputBoundary.execute(new FinishOrderInputData(session.getTruckId(), orderId));
    }
}
