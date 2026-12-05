package use_case.analysis.rank_item;

/** Sort key "least": fewest units sold first. */
public final class SortByLeastSold implements SortRanking {

    @Override
    public int compare(ItemSalesTotal a, ItemSalesTotal b) {
        // Fewer units first: a before b in the comparison puts the smaller number first.
        int byUnits = Integer.compare(a.getUnitsSold(), b.getUnitsSold());
        if (byUnits != 0) {
            return byUnits;
        }
        // Same units: less revenue first.
        int byRevenue = Long.compare(a.getRevenueCents(), b.getRevenueCents());
        if (byRevenue != 0) {
            return byRevenue;
        }
        // Still tied: item ID, so two different items never count as equal.
        return a.getItemId().compareTo(b.getItemId());
    }
}
