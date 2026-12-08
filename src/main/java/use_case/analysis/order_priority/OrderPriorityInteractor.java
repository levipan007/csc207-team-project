package use_case.analysis.order_priority;

import entity.Order;
import entity.OrderStatus;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import use_case.shared.DataAccessException;

/**
 * Suggests which open order to cook next. Orders already cooking come first, then the
 * order that has waited longest; ready orders are done cooking, so they get no rank.
 */
public final class OrderPriorityInteractor implements OrderPriorityInputBoundary {
    /**
     * Cooking orders first (false sorts before true), then the oldest order, then the
     * lower order number if two were placed at the same moment.
     */
    private static final Comparator<Order> COOKING_ORDER =
            Comparator.comparing((Order order) -> order.getStatus() != OrderStatus.IN_PROGRESS)
                    .thenComparing(Order::getCreatedAt)
                    .thenComparingInt(Order::getOrderNumber);

    private final OrderPriorityDataAccessInterface dataAccess;
    private final OrderPriorityOutputBoundary presenter;

    public OrderPriorityInteractor(OrderPriorityDataAccessInterface dataAccess,
                                   OrderPriorityOutputBoundary presenter) {
        this.dataAccess = dataAccess;
        this.presenter = presenter;
    }

    @Override
    public void execute(OrderPriorityInputData inputData) {
        String truckId = inputData.getTruckId();
        if (truckId == null || truckId.trim().isEmpty()) {
            presenter.prepareFailView("Log in to a truck to see which order to cook next.");
            return;
        }

        List<Order> openOrders;
        try {
            openOrders = dataAccess.findOpenOrders(truckId);
        }
        catch (DataAccessException exception) {
            presenter.prepareFailView(exception.getMessage());
            return;
        }

        // Only orders that still need cooking get a place in the queue.
        List<Order> toCook = new ArrayList<>();
        for (Order order : openOrders) {
            if (order.getStatus() == OrderStatus.PLACED || order.getStatus() == OrderStatus.IN_PROGRESS) {
                toCook.add(order);
            }
        }
        toCook.sort(COOKING_ORDER);

        List<PrioritizedOrder> queue = new ArrayList<>();
        for (int index = 0; index < toCook.size(); index++) {
            Order order = toCook.get(index);
            queue.add(new PrioritizedOrder(order.getId(), order.getOrderNumber(), index + 1,
                    order.getStatus() == OrderStatus.IN_PROGRESS));
        }
        // Nothing to cook is still a valid answer: an empty queue.
        presenter.prepareSuccessView(new OrderPriorityOutputData(queue));
    }
}
