package interface_adapter.ordering.mark_ready;

import interface_adapter.session.CurrentSession;
import java.util.Objects;
import use_case.ordering.mark_ready.MarkReadyInputBoundary;
import use_case.ordering.mark_ready.MarkReadyInputData;

/** Starts the use case for the truck in the current session. */
public final class MarkReadyController {
    private final MarkReadyInputBoundary inputBoundary;
    private final CurrentSession session;

    public MarkReadyController(MarkReadyInputBoundary inputBoundary, CurrentSession session) {
        this.inputBoundary = Objects.requireNonNull(inputBoundary);
        this.session = Objects.requireNonNull(session);
    }

    public void execute(String orderId) {
        inputBoundary.execute(new MarkReadyInputData(session.getTruckId(), orderId));
    }
}
