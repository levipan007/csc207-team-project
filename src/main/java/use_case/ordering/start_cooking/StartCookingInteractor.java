package use_case.ordering.start_cooking;

import entity.Order;
import java.util.Objects;
import java.util.Optional;
import use_case.ordering.order.OrderData;
import use_case.shared.DataAccessException;

/** Moves a placed order to in progress. */
public final class StartCookingInteractor implements StartCookingInputBoundary {
    private final StartCookingDataAccessInterface orders;
    private final StartCookingOutputBoundary presenter;

    public StartCookingInteractor(StartCookingDataAccessInterface orders, StartCookingOutputBoundary presenter) {
        this.orders = Objects.requireNonNull(orders, "orders");
        this.presenter = Objects.requireNonNull(presenter, "presenter");
    }

    @Override
    public void execute(StartCookingInputData inputData) {
        if (inputData == null || inputData.getTruckId() == null || inputData.getOrderId() == null) {
            presenter.prepareFailView("Choose an order to start cooking.");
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
            order.startCooking();
        }
        catch (IllegalStateException exception) {
            presenter.prepareFailView("Order #" + order.getOrderNumber() + " is " + label(order)
                    + ", so cooking can't start.");
            return;
        }
        try {
            orders.save(order);
        }
        catch (DataAccessException exception) {
            presenter.prepareFailView("Could not save the order. Please try again.");
            return;
        }
        presenter.prepareSuccessView(new StartCookingOutputData(new OrderData(order)));
    }

    private static String label(Order order) {
        return order.getStatus().name().toLowerCase().replace('_', ' ');
    }
}
