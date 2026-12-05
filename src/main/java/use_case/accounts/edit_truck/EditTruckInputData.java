package use_case.accounts.edit_truck;

/** The logged-in owner, their truck, and the new truck name and cuisine. */
public class EditTruckInputData {
    private final String ownerId;
    private final String truckId;
    private final String name;
    private final String cuisine;

    public EditTruckInputData(String ownerId, String truckId, String name, String cuisine) {
        this.ownerId = ownerId;
        this.truckId = truckId;
        this.name = name;
        this.cuisine = cuisine;
    }

    public String getOwnerId() {
        return ownerId;
    }

    public String getTruckId() {
        return truckId;
    }

    public String getName() {
        return name;
    }

    public String getCuisine() {
        return cuisine;
    }
}
