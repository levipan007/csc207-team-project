package data_access;

import entity.MenuItem;
import org.json.JSONArray;
import org.json.JSONObject;
import use_case.shared.DataAccessException;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/** Stores menu items in the Supabase {@code menu_items} table. */
public final class SupabaseMenuDataAccessObject implements MenuDataAccess {
    private static final String TABLE = "menu_items";

    private final SupabaseClient client;

    public SupabaseMenuDataAccessObject(SupabaseClient client) {
        this.client = Objects.requireNonNull(client, "A Supabase client is required.");
    }

    @Override
    public MenuItem get(String itemId) {
        final JSONArray rows = client.select(TABLE, "id=" + SupabaseClient.eq(itemId));
        if (rows.isEmpty()) {
            return null;
        }
        return fromRow(rows, 0);
    }

    @Override
    public List<MenuItem> getAllForTruck(String truckId) {
        final JSONArray rows = client.select(TABLE,
                "truck_id=" + SupabaseClient.eq(truckId) + "&order=created_at.asc,id.asc");
        final List<MenuItem> result = new ArrayList<>();
        for (int index = 0; index < rows.length(); index++) {
            result.add(fromRow(rows, index));
        }
        return result;
    }

    @Override
    public MenuItem createIfAbsent(MenuItem item) {
        Objects.requireNonNull(item, "A menu item is required.");
        client.insertIfAbsent(TABLE, toRow(item));
        final MenuItem stored = get(item.getId());
        if (stored == null) {
            throw new DataAccessException("Could not confirm the stored menu item. Retry with the same item ID.");
        }
        if (!stored.getTruckId().equals(item.getTruckId())) {
            throw new DataAccessException("An item ID belongs to another truck.");
        }
        return stored;
    }

    @Override
    public void save(MenuItem item) {
        Objects.requireNonNull(item, "A menu item is required.");
        final MenuItem previous = get(item.getId());
        if (previous != null && !previous.getTruckId().equals(item.getTruckId())) {
            throw new DataAccessException("An item ID cannot be moved to another truck.");
        }
        client.upsert(TABLE, toRow(item));
    }

    private static MenuItem fromRow(JSONArray rows, int index) {
        try {
            final JSONObject row = rows.getJSONObject(index);
            return new MenuItem(JsonFileStore.string(row, "id"), JsonFileStore.string(row, "truck_id"),
                    JsonFileStore.string(row, "name"), JsonFileStore.string(row, "description"),
                    JsonFileStore.number(row, "price_cents"), JsonFileStore.string(row, "image_reference"),
                    JsonFileStore.bool(row, "available"), JsonFileStore.bool(row, "archived"),
                    JsonFileStore.string(row, "category"),
                    Math.toIntExact(JsonFileStore.number(row, "prep_time_minutes")));
        }
        catch (RuntimeException exception) {
            throw new DataAccessException("Supabase returned a malformed menu item.", exception);
        }
    }

    private static JSONObject toRow(MenuItem item) {
        return new JSONObject().put("id", item.getId()).put("truck_id", item.getTruckId())
                .put("name", item.getName()).put("description", item.getDescription())
                .put("price_cents", item.getPriceCents()).put("image_reference", item.getImageReference())
                .put("available", item.isAvailable()).put("archived", item.isArchived())
                .put("category", item.getCategory()).put("prep_time_minutes", item.getPrepTimeMinutes());
    }
}
