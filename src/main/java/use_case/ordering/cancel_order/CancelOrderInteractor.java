package use_case.ordering.cancel_order;

import entity.Order;
import java.util.Objects;
import java.util.Optional;
import use_case.ordering.order.OrderData;
import use_case.shared.DataAccessException;

/** Cancels a placed or in-progress order. A cancelled order never counts as a sale. */
public final class CancelOrderInteractor implements CancelOrderInputBoundary {
    private final CancelOrderDataAccessInterface orders;
    private final CancelOrderOutputBoundary presenter;

    public CancelOrderInteractor(CancelOrderDataAccessInterface orders, CancelOrderOutputBoundary presenter) {
        this.orders = Objects.requireNonNull(orders, "orders");
        this.presenter = Objects.requireNonNull(presenter, "presenter");
    }

    @Override
    public void execute(CancelOrderInputData inputData) {
        if (inputData == null || inputData.getTruckId() == null || inputData.getOrderId() == null) {
            presenter.prepareFailView("Choose an order to cancel.");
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
            order.cancel();
        }
        catch (IllegalStateException exception) {
            presenter.prepareFailView("Order #" + order.getOrderNumber() + " is "
                    + order.getStatus().name().toLowerCase().replace('_', ' ') + ", so it can't be cancelled.");
            return;
        }
        try {
            orders.save(order);
        }
        catch (DataAccessException exception) {
            presenter.prepareFailView("Could not cancel the order. Please try again.");
            return;
        }
        presenter.prepareSuccessView(new CancelOrderOutputData(new OrderData(order)));
    }
}
