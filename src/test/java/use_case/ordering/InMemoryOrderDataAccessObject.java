package use_case.ordering;

import entity.Order;
import entity.OrderItem;
import entity.OrderStatus;
import use_case.ordering.cancel_order.CancelOrderDataAccessInterface;
import use_case.ordering.edit_order.EditOrderDataAccessInterface;
import use_case.ordering.finish_order.FinishOrderDataAccessInterface;
import use_case.ordering.mark_ready.MarkReadyDataAccessInterface;
import use_case.ordering.place_order.PlaceOrderDataAccessInterface;
import use_case.ordering.start_cooking.StartCookingDataAccessInterface;
import use_case.ordering.view_open_orders.ViewOpenOrdersDataAccessInterface;
import use_case.shared.DataAccessException;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Order storage for the ordering use-case tests. Keeps copies, like the JSON
 * storage does, so a test only sees changes that were saved. Set
 * {@link #failNextSave} to simulate a storage failure.
 */
public final class InMemoryOrderDataAccessObject implements PlaceOrderDataAccessInterface,
        EditOrderDataAccessInterface, CancelOrderDataAccessInterface, StartCookingDataAccessInterface,
        MarkReadyDataAccessInterface, FinishOrderDataAccessInterface, ViewOpenOrdersDataAccessInterface {
    private final Map<String, Order> orders = new LinkedHashMap<>();
    private boolean failNextSave;
    private int saveCount;

    @Override
    public int nextOrderNumber(String truckId, Instant dayStart, Instant dayEnd) {
        int highest = 0;
        for (Order order : orders.values()) {
            if (order.getTruckId().equals(truckId) && !order.getCreatedAt().isBefore(dayStart)
                    && order.getCreatedAt().isBefore(dayEnd)) {
                highest = Math.max(highest, order.getOrderNumber());
            }
        }
        return highest + 1;
    }

    @Override
    public void save(Order order) {
        if (failNextSave) {
            failNextSave = false;
            throw new DataAccessException("Cannot save orders.json; the existing data has not been replaced.");
        }
        orders.put(order.getId(), copy(order));
        saveCount++;
    }

    @Override
    public Optional<Order> findOrder(String truckId, String orderId) {
        final Order order = orders.get(orderId);
        if (order == null || !order.getTruckId().equals(truckId)) {
            return Optional.empty();
        }
        return Optional.of(copy(order));
    }

    @Override
    public List<Order> findOpenOrders(String truckId) {
        final List<Order> result = new ArrayList<>();
        for (Order order : orders.values()) {
            final OrderStatus status = order.getStatus();
            if (order.getTruckId().equals(truckId) && status != OrderStatus.COMPLETED
                    && status != OrderStatus.CANCELLED) {
                result.add(copy(order));
            }
        }
        result.sort(Comparator.comparingInt(Order::getOrderNumber));
        return result;
    }

    /** Makes the next save throw a {@link DataAccessException}. */
    public void failNextSave() {
        failNextSave = true;
    }

    /** How many saves succeeded, so tests can check that nothing was written. */
    public int getSaveCount() {
        return saveCount;
    }

    private static Order copy(Order order) {
        return Order.restore(order.getId(), order.getTruckId(), order.getOrderNumber(),
                new ArrayList<OrderItem>(order.getItems()), order.getStatus(), order.getCreatedAt(),
                order.getReadyAt(), order.getCompletedAt());
    }
}
