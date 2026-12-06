package use_case.menu_management.add_menu_item;

/** Values supplied when the user requests this action. */
public final class AddMenuItemInputData {
    private final String truckId;
    private final String itemId;
    private final String name;
    private final String description;
    private final String price;
    private final String imageReference;
    private final String category;
    private final String prepTime;

    public AddMenuItemInputData(String truckId, String itemId, String name, String description,
                                String price, String imageReference) {
        this(truckId, itemId, name, description, price, imageReference, "", "");
    }

    public AddMenuItemInputData(String truckId, String itemId, String name, String description,
                                String price, String imageReference, String category, String prepTime) {
        this.truckId = truckId;
        this.itemId = itemId;
        this.name = name;
        this.description = description;
        this.price = price;
        this.imageReference = imageReference;
        this.category = category;
        this.prepTime = prepTime;
    }

    public String getItemId() { return itemId; }
    public String getTruckId() { return truckId; }
    public String getName() { return name; }
    public String getDescription() { return description; }
    public String getPrice() { return price; }
    public String getImageReference() { return imageReference; }
    public String getCategory() { return category; }
    public String getPrepTime() { return prepTime; }
}
