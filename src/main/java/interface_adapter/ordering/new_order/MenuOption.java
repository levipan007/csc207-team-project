package interface_adapter.ordering.new_order;

import java.util.Objects;

/** One item the new-order grid can show, ready to display. */
public final class MenuOption {
    private final String id;
    private final String name;
    private final long priceCents;
    private final String category;
    private final boolean available;
    private final String imageReference;
    private final int prepTimeMinutes;

    public MenuOption(String id, String name, long priceCents, String category, boolean available) {
        this(id, name, priceCents, category, available, "");
    }

    /** @param imageReference a local image file for the card, or empty for the placeholder */
    public MenuOption(String id, String name, long priceCents, String category, boolean available,
                      String imageReference) {
        this(id, name, priceCents, category, available, imageReference, 0);
    }

    /** @param prepTimeMinutes how long the item takes to make, 0 when not set */
    public MenuOption(String id, String name, long priceCents, String category, boolean available,
                      String imageReference, int prepTimeMinutes) {
        this.prepTimeMinutes = Math.max(0, prepTimeMinutes);
        this.imageReference = imageReference == null ? "" : imageReference;
        this.id = Objects.requireNonNull(id);
        this.name = Objects.requireNonNull(name);
        this.priceCents = priceCents;
        this.category = Objects.requireNonNull(category);
        this.available = available;
    }

    public String getId() { return id; }
    public String getName() { return name; }
    public long getPriceCents() { return priceCents; }
    public String getCategory() { return category; }
    public boolean isAvailable() { return available; }
    public String getImageReference() { return imageReference; }
    public int getPrepTimeMinutes() { return prepTimeMinutes; }
}
