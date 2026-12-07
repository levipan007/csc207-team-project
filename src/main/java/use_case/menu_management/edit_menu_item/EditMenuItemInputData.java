package use_case.menu_management.edit_menu_item;

/** Values supplied when the user requests this action. */
public final class EditMenuItemInputData {
    private final String truckId;
    private final String itemId;
    private final String name;
    private final String description;
    private final String price;
    private final String imageReference;
    private final String category;
    private final String prepTime;

    /** Edits the original menu fields and keeps the stored category and prep time. */
    public EditMenuItemInputData(String truckId, String itemId, String name, String description, String price,
                                 String imageReference) {
        this(truckId, itemId, name, description, price, imageReference, null, null);
    }

    /** A null category or prep time keeps its current value. A blank value resets it to its default. */
    public EditMenuItemInputData(String truckId, String itemId, String name, String description, String price,
                                 String imageReference, String category, String prepTime) {
        this.truckId = truckId;
        this.itemId = itemId;
        this.name = name;
        this.description = description;
        this.price = price;
        this.imageReference = imageReference;
        this.category = category;
        this.prepTime = prepTime;
    }

    public String getTruckId() { return truckId; }
    public String getItemId() { return itemId; }
    public String getName() { return name; }
    public String getDescription() { return description; }
    public String getPrice() { return price; }
    public String getImageReference() { return imageReference; }
    public String getCategory() { return category; }
    public String getPrepTime() { return prepTime; }
}
