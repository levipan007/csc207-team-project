package interface_adapter.analysis.rank_item;

/** One display-ready line of the item ranking. All values are already formatted for the screen. */
public final class RankItemRow {
    private final int rank;
    private final String itemName;
    private final String unitsSold;
    private final String revenue;

    public RankItemRow(int rank, String itemName, String unitsSold, String revenue) {
        this.rank = rank;
        this.itemName = itemName;
        this.unitsSold = unitsSold;
        this.revenue = revenue;
    }

    public int getRank() { return rank; }
    public String getItemName() { return itemName; }
    public String getUnitsSold() { return unitsSold; }
    public String getRevenue() { return revenue; }
}
