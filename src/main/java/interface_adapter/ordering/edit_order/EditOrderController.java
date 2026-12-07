package interface_adapter.ordering.edit_order;

import interface_adapter.ordering.OrderLineInput;
import interface_adapter.session.CurrentSession;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import use_case.ordering.edit_order.EditOrderInputBoundary;
import use_case.ordering.edit_order.EditOrderInputData;
import use_case.ordering.order.OrderLineRequest;

/** Starts the Edit order use case for the truck in the current session. */
public final class EditOrderController {
    private final EditOrderInputBoundary inputBoundary;
    private final CurrentSession session;

    public EditOrderController(EditOrderInputBoundary inputBoundary, CurrentSession session) {
        this.inputBoundary = Objects.requireNonNull(inputBoundary);
        this.session = Objects.requireNonNull(session);
    }

    /** Saves {@code cart} as the order's complete list of lines. */
    public void execute(String orderId, List<OrderLineInput> cart) {
        final List<OrderLineRequest> lines = new ArrayList<>();
        for (OrderLineInput line : cart) {
            lines.add(new OrderLineRequest(line.getMenuItemId(), line.getQuantity(), line.getNote()));
        }
        inputBoundary.execute(new EditOrderInputData(session.getTruckId(), orderId, lines));
    }
}
