package use_case.analysis.rank_item;

/** Sort key "revenue": most revenue first. */
public final class SortByRevenue implements SortRanking {

    @Override
    public int compare(ItemSalesTotal a, ItemSalesTotal b) {
        // More revenue first: b before a in the comparison puts the bigger number first.
        int byRevenue = Long.compare(b.getRevenueCents(), a.getRevenueCents());
        if (byRevenue != 0) {
            return byRevenue;
        }
        // Same revenue: more units first.
        int byUnits = Integer.compare(b.getUnitsSold(), a.getUnitsSold());
        if (byUnits != 0) {
            return byUnits;
        }
        // Still tied: item ID, so two different items never count as equal.
        return a.getItemId().compareTo(b.getItemId());
    }
}
