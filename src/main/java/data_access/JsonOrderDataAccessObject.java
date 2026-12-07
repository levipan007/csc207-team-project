package data_access;

import entity.Order;
import entity.OrderItem;
import entity.OrderStatus;
import org.json.JSONArray;
import org.json.JSONObject;
import use_case.shared.DataAccessException;
import java.nio.file.Path;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

/**
 * Stores every truck's orders in orders.json, re-reading on every operation like
 * the menu storage. Order numbers count up per truck and start again at 1 each day.
 */
public final class JsonOrderDataAccessObject implements OrderDataAccess {
    private final Path path;
    private final Object lock;

    public JsonOrderDataAccessObject(Path directory) {
        path = Objects.requireNonNull(directory).toAbsolutePath().normalize().resolve("orders.json");
        lock = JsonFileStore.lockFor(path);
    }

    /**
     * The number the truck's next order gets: one more than its highest among the orders
     * placed in [dayStart, dayEnd), so the first order of each day is #1.
     */
    @Override
    public int nextOrderNumber(String truckId, Instant dayStart, Instant dayEnd) {
        synchronized (lock) {
            int highest = 0;
            for (Order order : readOrders().values()) {
                if (order.getTruckId().equals(truckId) && !order.getCreatedAt().isBefore(dayStart)
                        && order.getCreatedAt().isBefore(dayEnd)) {
                    highest = Math.max(highest, order.getOrderNumber());
                }
            }
            return Math.addExact(highest, 1);
        }
    }

    /** Adds the order, or replaces the saved order with the same ID. */
    @Override
    public void save(Order order) {
        Objects.requireNonNull(order, "An order is required.");
        synchronized (lock) {
            final Map<String, Order> orders = readOrders();
            final Order previous = orders.get(order.getId());
            if (previous != null && !previous.getTruckId().equals(order.getTruckId())) {
                throw new DataAccessException("An order ID cannot be moved to another truck.");
            }
            orders.put(order.getId(), order);
            writeOrders(orders);
        }
    }

    /** The truck's order with this ID; empty if there is none or it belongs to another truck. */
    @Override
    public Optional<Order> findOrder(String truckId, String orderId) {
        synchronized (lock) {
            final Order order = readOrders().get(orderId);
            if (order == null || !order.getTruckId().equals(truckId)) {
                return Optional.empty();
            }
            return Optional.of(order);
        }
    }

    /** The truck's placed, in-progress and ready orders, oldest number first. */
    @Override
    public List<Order> findOpenOrders(String truckId) {
        synchronized (lock) {
            final List<Order> result = new ArrayList<>();
            for (Order order : readOrders().values()) {
                if (order.getTruckId().equals(truckId) && isOpen(order.getStatus())) {
                    result.add(order);
                }
            }
            result.sort(Comparator.comparingInt(Order::getOrderNumber));
            return result;
        }
    }

    private static boolean isOpen(OrderStatus status) {
        return status == OrderStatus.PLACED || status == OrderStatus.IN_PROGRESS || status == OrderStatus.READY;
    }

    private Map<String, Order> readOrders() {
        final JSONArray rows = JsonFileStore.read(path, "orders").getJSONArray("orders");
        final Map<String, Order> orders = new LinkedHashMap<>();
        try {
            for (int index = 0; index < rows.length(); index++) {
                final Order order = fromJson(rows.getJSONObject(index));
                if (orders.put(order.getId(), order) != null) {
                    throw new IllegalArgumentException("Duplicate order ID.");
                }
            }
            return orders;
        }
        catch (RuntimeException exception) {
            throw JsonFileStore.malformed(path, exception);
        }
    }

    private void writeOrders(Map<String, Order> orders) {
        final JSONArray rows = new JSONArray();
        for (Order order : orders.values()) {
            rows.put(toJson(order));
        }
        JsonFileStore.write(path, new JSONObject().put("schemaVersion", 1).put("orders", rows));
    }

    private static Order fromJson(JSONObject row) {
        final List<OrderItem> items = new ArrayList<>();
        final JSONArray itemRows = row.getJSONArray("items");
        for (int index = 0; index < itemRows.length(); index++) {
            final JSONObject item = itemRows.getJSONObject(index);
            items.add(new OrderItem(JsonFileStore.string(item, "menuItemId"),
                    JsonFileStore.string(item, "nameAtOrder"), JsonFileStore.number(item, "unitPriceCents"),
                    Math.toIntExact(JsonFileStore.number(item, "quantity")), JsonFileStore.string(item, "note")));
        }
        return Order.restore(JsonFileStore.string(row, "id"), JsonFileStore.string(row, "truckId"),
                Math.toIntExact(JsonFileStore.number(row, "orderNumber")), items,
                OrderStatus.valueOf(JsonFileStore.string(row, "status")),
                Instant.parse(JsonFileStore.string(row, "createdAt")),
                optionalTime(row, "readyAt"), optionalTime(row, "completedAt"));
    }

    private static Instant optionalTime(JSONObject row, String key) {
        if (!row.has(key) || row.isNull(key)) {
            return null;
        }
        return Instant.parse(JsonFileStore.string(row, key));
    }

    private static JSONObject toJson(Order order) {
        final JSONArray items = new JSONArray();
        for (OrderItem item : order.getItems()) {
            items.put(new JSONObject().put("menuItemId", item.getMenuItemId())
                    .put("nameAtOrder", item.getNameAtOrder()).put("unitPriceCents", item.getUnitPriceCents())
                    .put("quantity", item.getQuantity()).put("note", item.getNote()));
        }
        return new JSONObject().put("id", order.getId()).put("truckId", order.getTruckId())
                .put("orderNumber", order.getOrderNumber()).put("status", order.getStatus().name())
                .put("createdAt", order.getCreatedAt().toString())
                .put("readyAt", order.getReadyAt() == null ? JSONObject.NULL : order.getReadyAt().toString())
                .put("completedAt", order.getCompletedAt() == null ? JSONObject.NULL
                        : order.getCompletedAt().toString())
                .put("items", items);
    }
}
