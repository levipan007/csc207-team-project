package data_access;

import entity.Owner;
import entity.Truck;
import java.util.Objects;
import org.json.JSONArray;
import org.json.JSONObject;
import use_case.shared.DataAccessException;

/**
 * Stores owners and trucks in the Supabase {@code owners} and {@code trucks} tables,
 * with the same rules as the JSON storage: usernames are kept lower case, a taken
 * username is refused, and an owner and their truck must point at each other.
 * Only the password hash is stored, never the password.
 */
public final class SupabaseAccountDataAccessObject implements AccountDataAccess {
    private static final String OWNERS = "owners";
    private static final String TRUCKS = "trucks";

    private final SupabaseClient client;

    public SupabaseAccountDataAccessObject(SupabaseClient client) {
        this.client = Objects.requireNonNull(client, "A Supabase client is required.");
    }

    @Override
    public boolean existsByUsername(String username) {
        return getByUsername(username) != null;
    }

    @Override
    public Owner getByUsername(String username) {
        if (username == null) {
            return null;
        }
        return firstOwner(client.select(OWNERS, "username=" + SupabaseClient.eq(username.trim().toLowerCase())));
    }

    @Override
    public Owner getOwner(String ownerId) {
        return ownerId == null ? null : firstOwner(client.select(OWNERS, "id=" + SupabaseClient.eq(ownerId)));
    }

    @Override
    public Truck getTruck(String truckId) {
        if (truckId == null) {
            return null;
        }
        final JSONArray rows = client.select(TRUCKS, "id=" + SupabaseClient.eq(truckId));
        if (rows.isEmpty()) {
            return null;
        }
        try {
            final JSONObject row = rows.getJSONObject(0);
            return new Truck(JsonFileStore.string(row, "id"), JsonFileStore.string(row, "owner_id"),
                    JsonFileStore.string(row, "name"), row.optString("cuisine", ""));
        }
        catch (RuntimeException exception) {
            throw new DataAccessException("Supabase returned a malformed truck.", exception);
        }
    }

    @Override
    public void saveOwner(Owner owner) {
        Objects.requireNonNull(owner, "An owner is required.");
        if (getTruck(owner.getTruckId()) == null) {
            throw new DataAccessException("The owner's truck is missing.");
        }
        checkUsernameFree(owner);
        client.upsert(OWNERS, ownerRow(owner));
    }

    @Override
    public void saveTruck(Truck truck) {
        Objects.requireNonNull(truck, "A truck is required.");
        if (getOwner(truck.getOwnerId()) == null) {
            throw new DataAccessException("The truck's owner is missing.");
        }
        client.upsert(TRUCKS, truckRow(truck));
    }

    @Override
    public void save(Owner owner, Truck truck) {
        Objects.requireNonNull(owner, "An owner is required.");
        Objects.requireNonNull(truck, "A truck is required.");
        if (!owner.getTruckId().equals(truck.getId()) || !truck.getOwnerId().equals(owner.getId())) {
            throw new DataAccessException("The owner and truck do not belong together.");
        }
        checkUsernameFree(owner);
        // The owner first: the table's unique username also stops two sign-ups racing.
        client.upsert(OWNERS, ownerRow(owner));
        client.upsert(TRUCKS, truckRow(truck));
    }

    private void checkUsernameFree(Owner owner) {
        final Owner holder = getByUsername(owner.getUsername());
        if (holder != null && !holder.getId().equals(owner.getId())) {
            throw new DataAccessException("That username is already taken.");
        }
    }

    private static Owner firstOwner(JSONArray rows) {
        if (rows.isEmpty()) {
            return null;
        }
        try {
            final JSONObject row = rows.getJSONObject(0);
            return new Owner(JsonFileStore.string(row, "id"), JsonFileStore.string(row, "username"),
                    JsonFileStore.string(row, "password_hash"), row.optString("display_name", ""),
                    row.optString("email", ""), JsonFileStore.string(row, "truck_id"));
        }
        catch (RuntimeException exception) {
            throw new DataAccessException("Supabase returned a malformed owner.", exception);
        }
    }

    private static JSONObject ownerRow(Owner owner) {
        return new JSONObject().put("id", owner.getId()).put("username", owner.getUsername())
                .put("password_hash", owner.getPasswordHash()).put("display_name", owner.getDisplayName())
                .put("email", owner.getEmail()).put("truck_id", owner.getTruckId());
    }

    private static JSONObject truckRow(Truck truck) {
        return new JSONObject().put("id", truck.getId()).put("owner_id", truck.getOwnerId())
                .put("name", truck.getName()).put("cuisine", truck.getCuisine());
    }
}
