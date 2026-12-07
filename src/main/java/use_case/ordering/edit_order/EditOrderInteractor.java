package use_case.ordering.edit_order;

import entity.MenuItem;
import entity.Order;
import entity.OrderItem;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import use_case.ordering.order.OrderData;
import use_case.ordering.order.OrderLineRequest;
import use_case.shared.DataAccessException;

/**
 * Replaces a placed or in-progress order's lines. Items already in the order keep
 * the name and price they were ordered at; newly added items are checked against
 * the menu like a new order.
 */
public final class EditOrderInteractor implements EditOrderInputBoundary {
    private final EditOrderDataAccessInterface orders;
    private final EditOrderMenuDataAccessInterface menu;
    private final EditOrderOutputBoundary presenter;

    public EditOrderInteractor(EditOrderDataAccessInterface orders, EditOrderMenuDataAccessInterface menu,
                               EditOrderOutputBoundary presenter) {
        this.orders = Objects.requireNonNull(orders, "orders");
        this.menu = Objects.requireNonNull(menu, "menu");
        this.presenter = Objects.requireNonNull(presenter, "presenter");
    }

    @Override
    public void execute(EditOrderInputData inputData) {
        if (inputData == null || inputData.getTruckId() == null || inputData.getOrderId() == null) {
            presenter.prepareFailView("Choose an order to edit.");
            return;
        }
        final List<OrderLineRequest> requested = inputData.getLines();
        if (requested == null || requested.isEmpty()) {
            presenter.prepareFailView("An order needs at least one item. Cancel the order instead.");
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
        if (!order.isEditable()) {
            presenter.prepareFailView("Order #" + order.getOrderNumber() + " is "
                    + order.getStatus().name().toLowerCase().replace('_', ' ') + ", so it can't be edited.");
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
            final String itemId = line.getMenuItemId().trim();
            OrderItem existing = null;
            for (OrderItem item : order.getItems()) {
                if (item.getMenuItemId().equals(itemId)) {
                    existing = item;
                    break;
                }
            }
            try {
                if (existing != null) {
                    items.add(new OrderItem(itemId, existing.getNameAtOrder(), existing.getUnitPriceCents(),
                            line.getQuantity(), line.getNote()));
                    continue;
                }
                final MenuItem item;
                try {
                    item = menu.get(itemId);
                }
                catch (DataAccessException exception) {
                    presenter.prepareFailView("Could not load the menu. Please try again.");
                    return;
                }
                if (item == null || !order.getTruckId().equals(item.getTruckId()) || item.isArchived()) {
                    presenter.prepareFailView("An item you added is no longer on the menu. "
                            + "Remove it and try again.");
                    return;
                }
                if (!item.isAvailable()) {
                    unavailable.add(item.getName());
                    continue;
                }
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
                    + ". Remove " + (unavailable.size() == 1 ? "it" : "them") + " to save the order.");
            return;
        }
        try {
            order.replaceItems(items);
            order.totalCents();
            orders.save(order);
        }
        catch (ArithmeticException exception) {
            presenter.prepareFailView(TOO_LARGE);
            return;
        }
        catch (DataAccessException exception) {
            presenter.prepareFailView("Could not save the order. Please try again.");
            return;
        }
        presenter.prepareSuccessView(new EditOrderOutputData(new OrderData(order)));
    }

    private static final String TOO_LARGE = "This order is too large. Lower a quantity and try again.";
}
