package use_case.analysis.rank_item;

/** Sort key "units": most units sold first. */
public final class SortByUnits extends TieBreakingSort {

    @Override
    protected int primary(ItemSalesTotal a, ItemSalesTotal b) {
        // More units first: b before a in the comparison puts the bigger number first.
        return Integer.compare(b.getUnitsSold(), a.getUnitsSold());
    }

    @Override
    protected int secondary(ItemSalesTotal a, ItemSalesTotal b) {
        // Same units: more revenue first.
        return Long.compare(b.getRevenueCents(), a.getRevenueCents());
    }
}
