package use_case.accounts.edit_truck;

import entity.Truck;

/** What the edit truck use case needs from storage. */
public interface EditTruckDataAccessInterface {
    /** Returns the truck with this ID, or null if there is none. */
    Truck getTruck(String truckId);

    /** Replaces the saved truck that has the same ID. */
    void saveTruck(Truck truck);
}
