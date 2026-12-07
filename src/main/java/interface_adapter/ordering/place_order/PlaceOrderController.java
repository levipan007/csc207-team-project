package interface_adapter.ordering.place_order;

import interface_adapter.ordering.OrderLineInput;
import interface_adapter.session.CurrentSession;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import use_case.ordering.order.OrderLineRequest;
import use_case.ordering.place_order.PlaceOrderInputBoundary;
import use_case.ordering.place_order.PlaceOrderInputData;

/** Starts the Place order use case for the truck in the current session. */
public final class PlaceOrderController {
    private final PlaceOrderInputBoundary inputBoundary;
    private final CurrentSession session;

    public PlaceOrderController(PlaceOrderInputBoundary inputBoundary, CurrentSession session) {
        this.inputBoundary = Objects.requireNonNull(inputBoundary);
        this.session = Objects.requireNonNull(session);
    }

    public void execute(List<OrderLineInput> cart) {
        final List<OrderLineRequest> lines = new ArrayList<>();
        for (OrderLineInput line : cart) {
            lines.add(new OrderLineRequest(line.getMenuItemId(), line.getQuantity(), line.getNote()));
        }
        inputBoundary.execute(new PlaceOrderInputData(session.getTruckId(), lines));
    }
}
