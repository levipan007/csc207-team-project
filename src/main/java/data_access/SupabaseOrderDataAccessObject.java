package data_access;

import entity.Order;
import entity.OrderItem;
import entity.OrderStatus;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.TreeMap;
import org.json.JSONArray;
import org.json.JSONObject;
import use_case.shared.DataAccessException;

/**
 * Stores orders in the Supabase {@code orders} and {@code order_items} tables, one
 * item row per line, numbered from 1. Like the JSON storage, order numbers count
 * up per truck within a day, and an order ID can't move to another truck.
 *
 * <p>Saving writes the order, then its lines, then removes lines an edit took
 * away. These are separate requests, so a failure part-way can leave the lines
 * out of date until the next save; saving again with the same order fixes it.
 */
public final class SupabaseOrderDataAccessObject implements OrderDataAccess {
    private static final String ORDERS = "orders";
    private static final String ITEMS = "order_items";
    private static final String OPEN = "in.(PLACED,IN_PROGRESS,READY)";

    private final SupabaseClient client;

    public SupabaseOrderDataAccessObject(SupabaseClient client) {
        this.client = Objects.requireNonNull(client, "A Supabase client is required.");
    }

    @Override
    public int nextOrderNumber(String truckId, Instant dayStart, Instant dayEnd) {
        final JSONArray rows = client.select(ORDERS, "truck_id=" + SupabaseClient.eq(truckId)
                + "&placed_at=" + SupabaseClient.time("gte", dayStart)
                + "&placed_at=" + SupabaseClient.time("lt", dayEnd)
                + "&select=number&order=number.desc&limit=1");
        try {
            final int highest = rows.isEmpty() ? 0 : Math.toIntExact(JsonFileStore.number(rows.getJSONObject(0),
                    "number"));
            return Math.addExact(highest, 1);
        }
        catch (RuntimeException exception) {
            throw new DataAccessException("Supabase returned a malformed order number.", exception);
        }
    }

    @Override
    public void save(Order order) {
        Objects.requireNonNull(order, "An order is required.");
        final JSONArray existing = client.select(ORDERS, "id=" + SupabaseClient.eq(order.getId())
                + "&select=truck_id");
        if (!existing.isEmpty() && !order.getTruckId().equals(existing.getJSONObject(0).optString("truck_id"))) {
            throw new DataAccessException("An order ID cannot be moved to another truck.");
        }
        client.upsert(ORDERS, new JSONObject().put("id", order.getId()).put("truck_id", order.getTruckId())
                .put("number", order.getOrderNumber()).put("status", order.getStatus().name())
                .put("placed_at", order.getCreatedAt().toString())
                .put("ready_at", time(order.getReadyAt())).put("completed_at", time(order.getCompletedAt()))
                .put("updated_at", Instant.now().toString()));
        final List<OrderItem> items = order.getItems();
        for (int index = 0; index < items.size(); index++) {
            final OrderItem item = items.get(index);
            client.upsert(ITEMS, new JSONObject().put("order_id", order.getId()).put("line_no", index + 1)
                    .put("item_id", item.getMenuItemId()).put("name_at_order", item.getNameAtOrder())
                    .put("unit_price_cents", item.getUnitPriceCents()).put("quantity", item.getQuantity())
                    .put("note", item.getNote()));
        }
        client.delete(ITEMS, "order_id=" + SupabaseClient.eq(order.getId()) + "&line_no=gt." + items.size());
    }

    @Override
    public Optional<Order> findOrder(String truckId, String orderId) {
        final JSONArray rows = client.select(ORDERS, "id=" + SupabaseClient.eq(orderId)
                + "&truck_id=" + SupabaseClient.eq(truckId) + "&select=*,order_items(*)");
        return rows.isEmpty() ? Optional.empty() : Optional.of(fromRow(rows.getJSONObject(0)));
    }

    @Override
    public List<Order> findOpenOrders(String truckId) {
        final JSONArray rows = client.select(ORDERS, "truck_id=" + SupabaseClient.eq(truckId)
                + "&status=" + OPEN + "&select=*,order_items(*)&order=number.asc,placed_at.asc");
        final List<Order> result = new ArrayList<>();
        for (int index = 0; index < rows.length(); index++) {
            result.add(fromRow(rows.getJSONObject(index)));
        }
        return result;
    }

    private static Object time(Instant instant) {
        return instant == null ? JSONObject.NULL : instant.toString();
    }

    private static Order fromRow(JSONObject row) {
        try {
            final TreeMap<Long, OrderItem> lines = new TreeMap<>();
            final JSONArray itemRows = row.getJSONArray(ITEMS);
            for (int index = 0; index < itemRows.length(); index++) {
                final JSONObject item = itemRows.getJSONObject(index);
                final OrderItem line = new OrderItem(JsonFileStore.string(item, "item_id"),
                        JsonFileStore.string(item, "name_at_order"), JsonFileStore.number(item, "unit_price_cents"),
                        Math.toIntExact(JsonFileStore.number(item, "quantity")), item.optString("note", ""));
                if (lines.put(JsonFileStore.number(item, "line_no"), line) != null) {
                    throw new IllegalArgumentException("Duplicate line number.");
                }
            }
            return Order.restore(JsonFileStore.string(row, "id"), JsonFileStore.string(row, "truck_id"),
                    Math.toIntExact(JsonFileStore.number(row, "number")), new ArrayList<>(lines.values()),
                    OrderStatus.valueOf(JsonFileStore.string(row, "status")),
                    parse(row.get("placed_at")), parse(row.opt("ready_at")), parse(row.opt("completed_at")));
        }
        catch (RuntimeException exception) {
            throw new DataAccessException("Supabase returned a malformed order.", exception);
        }
    }

    private static Instant parse(Object value) {
        if (value == null || JSONObject.NULL.equals(value)) {
            return null;
        }
        return OffsetDateTime.parse(value.toString()).toInstant();
    }
}
