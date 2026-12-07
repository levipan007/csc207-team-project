package use_case.analysis.rank_item;

/** Sort key "revenue": most revenue first. */
public final class SortByRevenue extends TieBreakingSort {

    @Override
    protected int primary(ItemSalesTotal a, ItemSalesTotal b) {
        // More revenue first: b before a in the comparison puts the bigger number first.
        return Long.compare(b.getRevenueCents(), a.getRevenueCents());
    }

    @Override
    protected int secondary(ItemSalesTotal a, ItemSalesTotal b) {
        // Same revenue: more units first.
        return Integer.compare(b.getUnitsSold(), a.getUnitsSold());
    }
}
