package use_case.accounts.login;

import entity.Owner;
import entity.Truck;

/** What the login use case needs from storage. */
public interface LoginDataAccessInterface {
    /** Returns the owner with this (lowercase) username, or null if there is none. */
    Owner getByUsername(String username);

    /** Returns the truck with this ID, or null if there is none. */
    Truck getTruck(String truckId);
}
