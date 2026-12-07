package use_case.ordering.finish_order;

import entity.CompletedSale;
import entity.Order;
import java.time.Clock;
import java.util.Objects;
import java.util.Optional;
import use_case.ordering.order.OrderData;
import use_case.shared.DataAccessException;

/**
 * Hands a ready order over: marks it completed and records it as a sale. The sale
 * is saved first, under the order's ID, so a retry after a failed order save
 * replaces the sale instead of counting it twice.
 */
public final class FinishOrderInteractor implements FinishOrderInputBoundary {
    private final FinishOrderDataAccessInterface orders;
    private final FinishOrderSalesDataAccessInterface sales;
    private final FinishOrderOutputBoundary presenter;
    private final Clock clock;

    public FinishOrderInteractor(FinishOrderDataAccessInterface orders, FinishOrderSalesDataAccessInterface sales,
                                 FinishOrderOutputBoundary presenter, Clock clock) {
        this.orders = Objects.requireNonNull(orders, "orders");
        this.sales = Objects.requireNonNull(sales, "sales");
        this.presenter = Objects.requireNonNull(presenter, "presenter");
        this.clock = Objects.requireNonNull(clock, "clock");
    }

    @Override
    public void execute(FinishOrderInputData inputData) {
        if (inputData == null || inputData.getTruckId() == null || inputData.getOrderId() == null) {
            presenter.prepareFailView("Choose an order to finish.");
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
            order.complete(clock.instant());
        }
        catch (IllegalStateException | IllegalArgumentException exception) {
            presenter.prepareFailView("Order #" + order.getOrderNumber() + " is "
                    + order.getStatus().name().toLowerCase().replace('_', ' ') + ", so it can't be finished yet.");
            return;
        }
        final CompletedSale sale = order.toCompletedSale();
        try {
            sales.saveSale(sale);
        }
        catch (DataAccessException exception) {
            presenter.prepareFailView("Could not record the sale. The order is still ready; please try again.");
            return;
        }
        try {
            orders.save(order);
        }
        catch (DataAccessException exception) {
            presenter.prepareFailView("The sale was recorded, but the order could not be closed. "
                    + "Please try again.");
            return;
        }
        presenter.prepareSuccessView(new FinishOrderOutputData(new OrderData(order)));
    }
}
