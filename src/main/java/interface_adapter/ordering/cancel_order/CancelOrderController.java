package interface_adapter.ordering.cancel_order;

import interface_adapter.session.CurrentSession;
import java.util.Objects;
import use_case.ordering.cancel_order.CancelOrderInputBoundary;
import use_case.ordering.cancel_order.CancelOrderInputData;

/** Starts the Cancel order use case for the truck in the current session. */
public final class CancelOrderController {
    private final CancelOrderInputBoundary inputBoundary;
    private final CurrentSession session;

    public CancelOrderController(CancelOrderInputBoundary inputBoundary, CurrentSession session) {
        this.inputBoundary = Objects.requireNonNull(inputBoundary);
        this.session = Objects.requireNonNull(session);
    }

    public void execute(String orderId) {
        inputBoundary.execute(new CancelOrderInputData(session.getTruckId(), orderId));
    }
}
