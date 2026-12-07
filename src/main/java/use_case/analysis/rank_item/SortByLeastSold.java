package use_case.analysis.rank_item;

/** Sort key "least": fewest units sold first. */
public final class SortByLeastSold extends TieBreakingSort {

    @Override
    protected int primary(ItemSalesTotal a, ItemSalesTotal b) {
        // Fewer units first: a before b in the comparison puts the smaller number first.
        return Integer.compare(a.getUnitsSold(), b.getUnitsSold());
    }

    @Override
    protected int secondary(ItemSalesTotal a, ItemSalesTotal b) {
        // Same units: less revenue first.
        return Long.compare(a.getRevenueCents(), b.getRevenueCents());
    }
}
