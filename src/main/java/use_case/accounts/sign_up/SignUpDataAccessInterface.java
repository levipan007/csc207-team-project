package use_case.accounts.sign_up;

import entity.Owner;
import entity.Truck;

/** What the sign up use case needs from storage. */
public interface SignUpDataAccessInterface {
    /** True if an account already uses this (lowercase) username. */
    boolean existsByUsername(String username);

    /** Saves a new owner together with their truck. */
    void save(Owner owner, Truck truck);

    /**
     * Saves a new account. Storage that keeps the owner's hash ignores the raw password;
     * storage that checks passwords itself, like Supabase Auth, registers it there.
     */
    default void save(Owner owner, Truck truck, String rawPassword) {
        save(owner, truck);
    }
}
