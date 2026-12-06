package use_case.ordering.view_open_orders;

import entity.Order;
import java.time.Clock;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import use_case.ordering.order.OrderData;
import use_case.ordering.order.OrderDay;
import use_case.shared.DataAccessException;

/** Loads the truck's open orders, e.g. for the cooking board after logging in. */
public final class ViewOpenOrdersInteractor implements ViewOpenOrdersInputBoundary {
    private final ViewOpenOrdersDataAccessInterface orders;
    private final ViewOpenOrdersOutputBoundary presenter;
    private final Clock clock;

    public ViewOpenOrdersInteractor(ViewOpenOrdersDataAccessInterface orders,
                                    ViewOpenOrdersOutputBoundary presenter, Clock clock) {
        this.orders = Objects.requireNonNull(orders, "orders");
        this.presenter = Objects.requireNonNull(presenter, "presenter");
        this.clock = Objects.requireNonNull(clock, "clock");
    }

    @Override
    public void execute(ViewOpenOrdersInputData inputData) {
        if (inputData == null || inputData.getTruckId() == null || inputData.getTruckId().trim().isEmpty()) {
            presenter.prepareFailView("Log in to see orders.");
            return;
        }
        final String truckId = inputData.getTruckId().trim();
        final List<OrderData> open = new ArrayList<>();
        final int next;
        try {
            for (Order order : orders.findOpenOrders(truckId)) {
                open.add(new OrderData(order));
            }
            next = orders.nextOrderNumber(truckId, OrderDay.start(clock), OrderDay.end(clock));
        }
        catch (DataAccessException exception) {
            presenter.prepareFailView("Could not load orders. Please try again.");
            return;
        }
        presenter.prepareSuccessView(new ViewOpenOrdersOutputData(open, next));
    }
}
