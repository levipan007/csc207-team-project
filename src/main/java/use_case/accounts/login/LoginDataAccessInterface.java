package use_case.accounts.login;

import entity.Owner;
import entity.Truck;
import use_case.accounts.PasswordHasher;

/** What the login use case needs from storage. */
public interface LoginDataAccessInterface {
    /** Returns the owner with this (lowercase) username, or null if there is none. */
    Owner getByUsername(String username);

    /** Returns the truck with this ID, or null if there is none. */
    Truck getTruck(String truckId);

    /**
     * The owner whose username and password match, or null. By default this checks the
     * password against the stored hash. Storage that checks passwords itself, like
     * Supabase Auth, overrides it and never keeps a hash.
     */
    default Owner authenticate(String username, String rawPassword, PasswordHasher hasher) {
        final Owner owner = getByUsername(username);
        return owner != null && hasher.matches(rawPassword, owner.getPasswordHash()) ? owner : null;
    }
}
