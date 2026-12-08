package data_access;

import entity.Owner;
import entity.Truck;
import java.nio.charset.StandardCharsets;
import java.util.Objects;
import java.util.regex.Pattern;
import org.json.JSONArray;
import org.json.JSONObject;
import use_case.accounts.PasswordHasher;
import use_case.shared.DataAccessException;

/**
 * Stores owners and trucks in the Supabase {@code owners} and {@code trucks} tables,
 * and leaves passwords to Supabase Auth: no password or hash is ever stored in our
 * tables. Each username becomes a stand-in email for Auth (see {@link #authEmail}).
 *
 * <p>Logging in gives the {@link SupabaseClient} the owner's access token, and the
 * database's row-level security then only shows and accepts that owner's own rows.
 * Until then, the only thing the app can ask is whether a username is taken.
 */
public final class SupabaseAccountDataAccessObject implements AccountDataAccess {
    /**
     * Owner needs a non-blank hash, but Supabase owners have none. This placeholder
     * never matches a password, since PBKDF2 hashes start with "pbkdf2$".
     */
    static final String NO_HASH = "supabase-auth";
    private static final String DOMAIN = "trucktrack.app";
    private static final Pattern PLAIN = Pattern.compile("[a-z0-9._-]+");
    private static final String OWNERS = "owners";
    private static final String TRUCKS = "trucks";

    private final SupabaseClient client;

    public SupabaseAccountDataAccessObject(SupabaseClient client) {
        this.client = Objects.requireNonNull(client, "A Supabase client is required.");
    }

    /**
     * The email Supabase Auth knows this username by. Simple usernames read as
     * themselves ("sophie@trucktrack.app"); anything else is spelled out in hex, so
     * every username maps to exactly one valid email.
     */
    static String authEmail(String username) {
        final String clean = username.trim().toLowerCase();
        if (PLAIN.matcher(clean).matches()) {
            return clean + "@" + DOMAIN;
        }
        final StringBuilder hex = new StringBuilder("u-");
        for (byte value : clean.getBytes(StandardCharsets.UTF_8)) {
            hex.append(String.format("%02x", value));
        }
        return hex + "@" + DOMAIN;
    }

    @Override
    public boolean existsByUsername(String username) {
        if (username == null) {
            return false;
        }
        final String reply = client.rpc("username_taken",
                new JSONObject().put("p_username", username.trim().toLowerCase())).trim();
        if (!"true".equals(reply) && !"false".equals(reply)) {
            throw new DataAccessException("Supabase returned an unreadable username check.");
        }
        return "true".equals(reply);
    }

    @Override
    public Owner authenticate(String username, String rawPassword, PasswordHasher hasher) {
        if (username == null || rawPassword == null || !client.signIn(authEmail(username), rawPassword)) {
            return null;
        }
        final Owner owner = getByUsername(username);
        if (owner == null) {
            // Signed up with Auth, but the owner row never got saved: treat as no account.
            client.signOut();
        }
        return owner;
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
        client.upsert(OWNERS, ownerRow(owner));
    }

    @Override
    public void saveTruck(Truck truck) {
        Objects.requireNonNull(truck, "A truck is required.");
        client.upsert(TRUCKS, truckRow(truck));
    }

    /** Supabase needs the password to create the login; sign up calls the three-argument save. */
    @Override
    public void save(Owner owner, Truck truck) {
        throw new DataAccessException("Saving a new Supabase account needs the password.");
    }

    /**
     * Registers the login with Supabase Auth, then saves the owner and truck as that
     * user. If an earlier sign-up created the login but failed before saving the
     * rows, the same username and password finish it instead of being stuck.
     */
    @Override
    public void save(Owner owner, Truck truck, String rawPassword) {
        Objects.requireNonNull(owner, "An owner is required.");
        Objects.requireNonNull(truck, "A truck is required.");
        if (!owner.getTruckId().equals(truck.getId()) || !truck.getOwnerId().equals(owner.getId())) {
            throw new DataAccessException("The owner and truck do not belong together.");
        }
        final String email = authEmail(owner.getUsername());
        if (client.signUp(email, rawPassword) == null && !client.signIn(email, rawPassword)) {
            throw new DataAccessException("That username is already taken.");
        }
        try {
            // The owner first: the truck row must point at an existing owner.
            client.upsert(OWNERS, ownerRow(owner));
            client.upsert(TRUCKS, truckRow(truck));
        }
        finally {
            // Sign up ends on the login screen, so don't stay logged in.
            client.signOut();
        }
    }

    @Override
    public void endSession() {
        client.signOut();
    }

    private static Owner firstOwner(JSONArray rows) {
        if (rows.isEmpty()) {
            return null;
        }
        try {
            final JSONObject row = rows.getJSONObject(0);
            return new Owner(JsonFileStore.string(row, "id"), JsonFileStore.string(row, "username"), NO_HASH,
                    row.optString("display_name", ""), row.optString("email", ""),
                    JsonFileStore.string(row, "truck_id"));
        }
        catch (RuntimeException exception) {
            throw new DataAccessException("Supabase returned a malformed owner.", exception);
        }
    }

    /** No password or hash: Supabase Auth keeps the login, and auth_user_id is filled in by the database. */
    private static JSONObject ownerRow(Owner owner) {
        return new JSONObject().put("id", owner.getId()).put("username", owner.getUsername())
                .put("display_name", owner.getDisplayName()).put("email", owner.getEmail())
                .put("truck_id", owner.getTruckId());
    }

    private static JSONObject truckRow(Truck truck) {
        return new JSONObject().put("id", truck.getId()).put("owner_id", truck.getOwnerId())
                .put("name", truck.getName()).put("cuisine", truck.getCuisine());
    }
}
