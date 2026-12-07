package use_case.ordering.place_order;

import entity.MenuItem;
import entity.Order;
import entity.OrderItem;
import java.time.Clock;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import java.util.function.Supplier;
import use_case.ordering.order.OrderData;
import use_case.ordering.order.OrderDay;
import use_case.ordering.order.OrderLineRequest;
import use_case.shared.DataAccessException;

/**
 * Places a new order. Every item is looked up again on submit, so an item that
 * was archived or sold out after the screen loaded is still refused, and the
 * name and price come from the menu rather than from the screen.
 */
public final class PlaceOrderInteractor implements PlaceOrderInputBoundary {
    private static final String TOO_LARGE = "This order is too large. Lower a quantity and try again.";

    private final PlaceOrderDataAccessInterface orders;
    private final PlaceOrderMenuDataAccessInterface menu;
    private final PlaceOrderOutputBoundary presenter;
    private final Clock clock;
    private final Supplier<String> idSupplier;

    public PlaceOrderInteractor(PlaceOrderDataAccessInterface orders, PlaceOrderMenuDataAccessInterface menu,
                                PlaceOrderOutputBoundary presenter, Clock clock) {
        this(orders, menu, presenter, clock, () -> UUID.randomUUID().toString());
    }

    public PlaceOrderInteractor(PlaceOrderDataAccessInterface orders, PlaceOrderMenuDataAccessInterface menu,
                                PlaceOrderOutputBoundary presenter, Clock clock, Supplier<String> idSupplier) {
        this.orders = Objects.requireNonNull(orders, "orders");
        this.menu = Objects.requireNonNull(menu, "menu");
        this.presenter = Objects.requireNonNull(presenter, "presenter");
        this.clock = Objects.requireNonNull(clock, "clock");
        this.idSupplier = Objects.requireNonNull(idSupplier, "idSupplier");
    }

    @Override
    public void execute(PlaceOrderInputData inputData) {
        if (inputData == null || inputData.getTruckId() == null || inputData.getTruckId().trim().isEmpty()) {
            presenter.prepareFailView("Log in to take orders.");
            return;
        }
        final String truckId = inputData.getTruckId().trim();
        final List<OrderLineRequest> requested = inputData.getLines();
        if (requested == null || requested.isEmpty()) {
            presenter.prepareFailView("Add at least one item before placing the order.");
            return;
        }
        final List<OrderItem> items = new ArrayList<>();
        final List<String> unavailable = new ArrayList<>();
        for (OrderLineRequest line : requested) {
            if (line == null || line.getMenuItemId() == null || line.getMenuItemId().trim().isEmpty()) {
                presenter.prepareFailView("Each line needs a menu item.");
                return;
            }
            if (line.getQuantity() < 1) {
                presenter.prepareFailView("Quantity must be at least 1.");
                return;
            }
            final MenuItem item;
            try {
                item = menu.get(line.getMenuItemId().trim());
            }
            catch (DataAccessException exception) {
                presenter.prepareFailView("Could not load the menu. Please try again.");
                return;
            }
            if (item == null || !truckId.equals(item.getTruckId()) || item.isArchived()) {
                presenter.prepareFailView("An item in this order is no longer on the menu. "
                        + "Remove it and try again.");
                return;
            }
            if (!item.isAvailable()) {
                unavailable.add(item.getName());
                continue;
            }
            try {
                items.add(new OrderItem(item.getId(), item.getName(), item.getPriceCents(), line.getQuantity(),
                        line.getNote()));
            }
            catch (ArithmeticException exception) {
                presenter.prepareFailView(TOO_LARGE);
                return;
            }
        }
        if (!unavailable.isEmpty()) {
            presenter.prepareFailView("Sold out: " + String.join(", ", unavailable)
                    + ". Remove " + (unavailable.size() == 1 ? "it" : "them") + " to place the order.");
            return;
        }
        final Order order;
        try {
            final int number = orders.nextOrderNumber(truckId, OrderDay.start(clock), OrderDay.end(clock));
            order = new Order(idSupplier.get(), truckId, number, items, clock.instant());
            orders.save(order);
        }
        catch (DataAccessException exception) {
            presenter.prepareFailView("Could not save the order. Please try again.");
            return;
        }
        catch (ArithmeticException exception) {
            presenter.prepareFailView(TOO_LARGE);
            return;
        }
        presenter.prepareSuccessView(new PlaceOrderOutputData(new OrderData(order)));
    }
}
