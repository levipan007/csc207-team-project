package use_case.analysis.rank_item;

/** Sort key "units": most units sold first. */
public final class SortByUnits implements SortRanking {

    @Override
    public int compare(ItemSalesTotal a, ItemSalesTotal b) {
        // More units first: b before a in the comparison puts the bigger number first.
        int byUnits = Integer.compare(b.getUnitsSold(), a.getUnitsSold());
        if (byUnits != 0) {
            return byUnits;
        }
        // Same units: more revenue first.
        int byRevenue = Long.compare(b.getRevenueCents(), a.getRevenueCents());
        if (byRevenue != 0) {
            return byRevenue;
        }
        // Still tied: item ID, so two different items never count as equal.
        return a.getItemId().compareTo(b.getItemId());
    }
}
