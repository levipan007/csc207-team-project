package data_access;

import entity.Owner;
import entity.Truck;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import org.json.JSONArray;
import org.json.JSONObject;
import use_case.shared.DataAccessException;

/**
 * Stores owners and their trucks in accounts.json. Each row holds one owner and
 * their truck. Only the password hash is saved, never the raw password.
 */
public final class JsonAccountDataAccessObject implements AccountDataAccess {
    private static final String ARRAY = "accounts";

    private final Path path;
    private final Object lock;

    public JsonAccountDataAccessObject(Path directory) {
        path = Objects.requireNonNull(directory).toAbsolutePath().normalize().resolve("accounts.json");
        lock = JsonFileStore.lockFor(path);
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
        String wanted = username.trim().toLowerCase();
        synchronized (lock) {
            for (Account account : readAccounts()) {
                if (account.owner.getUsername().equals(wanted)) {
                    return account.owner;
                }
            }
        }
        return null;
    }

    @Override
    public Truck getTruck(String truckId) {
        synchronized (lock) {
            for (Account account : readAccounts()) {
                if (account.truck.getId().equals(truckId)) {
                    return account.truck;
                }
            }
        }
        return null;
    }

    @Override
    public Owner getOwner(String ownerId) {
        synchronized (lock) {
            for (Account account : readAccounts()) {
                if (account.owner.getId().equals(ownerId)) {
                    return account.owner;
                }
            }
        }
        return null;
    }

    @Override
    public void saveOwner(Owner owner) {
        Objects.requireNonNull(owner, "An owner is required.");
        synchronized (lock) {
            Truck truck = getTruck(owner.getTruckId());
            if (truck == null) {
                throw new DataAccessException("The owner's truck is missing.");
            }
            save(owner, truck);
        }
    }

    @Override
    public void saveTruck(Truck truck) {
        Objects.requireNonNull(truck, "A truck is required.");
        synchronized (lock) {
            Owner owner = getOwner(truck.getOwnerId());
            if (owner == null) {
                throw new DataAccessException("The truck's owner is missing.");
            }
            save(owner, truck);
        }
    }

    @Override
    public void save(Owner owner, Truck truck) {
        Objects.requireNonNull(owner, "An owner is required.");
        Objects.requireNonNull(truck, "A truck is required.");
        if (!owner.getTruckId().equals(truck.getId()) || !truck.getOwnerId().equals(owner.getId())) {
            throw new DataAccessException("The owner and truck do not belong together.");
        }
        synchronized (lock) {
            List<Account> accounts = readAccounts();
            JSONArray rows = new JSONArray();
            boolean replaced = false;
            for (Account account : accounts) {
                if (account.owner.getId().equals(owner.getId())) {
                    rows.put(toJson(owner, truck));
                    replaced = true;
                }
                else if (account.owner.getUsername().equals(owner.getUsername())) {
                    throw new DataAccessException("That username is already taken.");
                }
                else {
                    rows.put(toJson(account.owner, account.truck));
                }
            }
            if (!replaced) {
                rows.put(toJson(owner, truck));
            }
            JsonFileStore.write(path, new JSONObject().put("schemaVersion", 1).put(ARRAY, rows));
        }
    }

    private List<Account> readAccounts() {
        JSONArray rows = JsonFileStore.read(path, ARRAY).getJSONArray(ARRAY);
        List<Account> accounts = new ArrayList<>();
        try {
            for (int index = 0; index < rows.length(); index++) {
                JSONObject row = rows.getJSONObject(index);
                Owner owner = new Owner(JsonFileStore.string(row, "ownerId"),
                        JsonFileStore.string(row, "username"), JsonFileStore.string(row, "passwordHash"),
                        JsonFileStore.string(row, "displayName"), JsonFileStore.string(row, "email"),
                        JsonFileStore.string(row, "truckId"));
                Truck truck = new Truck(JsonFileStore.string(row, "truckId"), owner.getId(),
                        JsonFileStore.string(row, "truckName"), JsonFileStore.string(row, "cuisine"));
                accounts.add(new Account(owner, truck));
            }
            return accounts;
        }
        catch (RuntimeException exception) {
            throw JsonFileStore.malformed(path, exception);
        }
    }

    private static JSONObject toJson(Owner owner, Truck truck) {
        return new JSONObject().put("ownerId", owner.getId()).put("username", owner.getUsername())
                .put("passwordHash", owner.getPasswordHash()).put("displayName", owner.getDisplayName())
                .put("email", owner.getEmail()).put("truckId", truck.getId())
                .put("truckName", truck.getName()).put("cuisine", truck.getCuisine());
    }

    /** One row of the file. */
    private static final class Account {
        private final Owner owner;
        private final Truck truck;

        private Account(Owner owner, Truck truck) {
            this.owner = owner;
            this.truck = truck;
        }
    }
}
