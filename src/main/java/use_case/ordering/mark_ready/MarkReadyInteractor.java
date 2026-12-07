package use_case.ordering.mark_ready;

import entity.Order;
import java.time.Clock;
import java.util.Objects;
import java.util.Optional;
import use_case.ordering.order.OrderData;
import use_case.shared.DataAccessException;

/**
 * Moves an in-progress order to ready, then announces its number. The
 * announcement happens only after the order is saved, and a failed announcement
 * never undoes or fails the change.
 */
public final class MarkReadyInteractor implements MarkReadyInputBoundary {
    private final MarkReadyDataAccessInterface orders;
    private final OrderAnnouncer announcer;
    private final MarkReadyOutputBoundary presenter;
    private final Clock clock;

    public MarkReadyInteractor(MarkReadyDataAccessInterface orders, OrderAnnouncer announcer,
                               MarkReadyOutputBoundary presenter, Clock clock) {
        this.orders = Objects.requireNonNull(orders, "orders");
        this.announcer = Objects.requireNonNull(announcer, "announcer");
        this.presenter = Objects.requireNonNull(presenter, "presenter");
        this.clock = Objects.requireNonNull(clock, "clock");
    }

    @Override
    public void execute(MarkReadyInputData inputData) {
        if (inputData == null || inputData.getTruckId() == null || inputData.getOrderId() == null) {
            presenter.prepareFailView("Choose an order to mark ready.");
            return;
        }
        final Optional<Order> found;
        try {
            found = orders.findOrder(inputData.getTruckId(), inputData.getOrderId());
        }
        catch (DataAccessException exception) {
            presenter.prepareFailView("Could not load the order. Please try again.");
            return;
        }
        if (found.isEmpty()) {
            presenter.prepareFailView("That order was not found.");
            return;
        }
        final Order order = found.get();
        try {
            order.markReady(clock.instant());
        }
        catch (IllegalStateException | IllegalArgumentException exception) {
            presenter.prepareFailView("Order #" + order.getOrderNumber() + " is "
                    + order.getStatus().name().toLowerCase().replace('_', ' ') + ", so it can't be marked ready.");
            return;
        }
        try {
            orders.save(order);
        }
        catch (DataAccessException exception) {
            presenter.prepareFailView("Could not save the order. Please try again.");
            return;
        }
        try {
            announcer.announce(order.getOrderNumber());
        }
        catch (RuntimeException ignored) {
            // The order is ready and saved; a broken speaker must not hide that.
        }
        presenter.prepareSuccessView(new MarkReadyOutputData(new OrderData(order)));
    }
}
