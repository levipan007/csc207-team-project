package use_case.analysis.rank_item;

/** One menu item's sales added up over the chosen period (not yet sorted or formatted). */
public final class ItemSalesTotal {
    private final String itemId;
    private final String name;
    private final int unitsSold;
    private final long revenueCents;
    private final int previousUnitsSold;

    public ItemSalesTotal(String itemId, String name, int unitsSold, long revenueCents, int previousUnitsSold) {
        this.itemId = itemId;
        this.name = name;
        this.unitsSold = unitsSold;
        this.revenueCents = revenueCents;
        this.previousUnitsSold = previousUnitsSold;
    }

    public String getItemId() { return itemId; }
    public String getName() { return name; }
    public int getUnitsSold() { return unitsSold; }
    public long getRevenueCents() { return revenueCents; }
    /** Units sold in the period just before the chosen one, used by the trending sort. */
    public int getPreviousUnitsSold() { return previousUnitsSold; }
}
