package interface_adapter.ordering.start_cooking;

import interface_adapter.session.CurrentSession;
import java.util.Objects;
import use_case.ordering.start_cooking.StartCookingInputBoundary;
import use_case.ordering.start_cooking.StartCookingInputData;

/** Starts the use case for the truck in the current session. */
public final class StartCookingController {
    private final StartCookingInputBoundary inputBoundary;
    private final CurrentSession session;

    public StartCookingController(StartCookingInputBoundary inputBoundary, CurrentSession session) {
        this.inputBoundary = Objects.requireNonNull(inputBoundary);
        this.session = Objects.requireNonNull(session);
    }

    public void execute(String orderId) {
        inputBoundary.execute(new StartCookingInputData(session.getTruckId(), orderId));
    }
}
