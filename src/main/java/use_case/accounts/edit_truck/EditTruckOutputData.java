package use_case.accounts.edit_truck;

/** The saved truck name and cuisine. */
public class EditTruckOutputData {
    private final String name;
    private final String cuisine;

    public EditTruckOutputData(String name, String cuisine) {
        this.name = name;
        this.cuisine = cuisine;
    }

    public String getName() {
        return name;
    }

    public String getCuisine() {
        return cuisine;
    }
}
