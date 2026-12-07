package interface_adapter.ordering.view_order_menu;

import interface_adapter.session.CurrentSession;
import java.util.Objects;
import use_case.ordering.view_order_menu.ViewOrderMenuInputBoundary;
import use_case.ordering.view_order_menu.ViewOrderMenuInputData;

/** Loads the menu tiles for the truck in the current session. */
public final class ViewOrderMenuController {
    private final ViewOrderMenuInputBoundary inputBoundary;
    private final CurrentSession session;

    public ViewOrderMenuController(ViewOrderMenuInputBoundary inputBoundary, CurrentSession session) {
        this.inputBoundary = Objects.requireNonNull(inputBoundary);
        this.session = Objects.requireNonNull(session);
    }

    public void execute() {
        inputBoundary.execute(new ViewOrderMenuInputData(session.getTruckId()));
    }
}
