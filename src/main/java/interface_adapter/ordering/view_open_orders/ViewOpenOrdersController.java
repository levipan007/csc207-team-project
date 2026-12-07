package interface_adapter.ordering.view_open_orders;

import interface_adapter.session.CurrentSession;
import java.util.Objects;
import use_case.ordering.view_open_orders.ViewOpenOrdersInputBoundary;
import use_case.ordering.view_open_orders.ViewOpenOrdersInputData;

/** Loads the open orders for the truck in the current session. */
public final class ViewOpenOrdersController {
    private final ViewOpenOrdersInputBoundary inputBoundary;
    private final CurrentSession session;

    public ViewOpenOrdersController(ViewOpenOrdersInputBoundary inputBoundary, CurrentSession session) {
        this.inputBoundary = Objects.requireNonNull(inputBoundary);
        this.session = Objects.requireNonNull(session);
    }

    public void execute() {
        inputBoundary.execute(new ViewOpenOrdersInputData(session.getTruckId()));
    }
}
