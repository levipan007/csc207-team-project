package use_case.analysis.rank_item;

/** Sort key "trending": biggest rise in units sold compared with the previous period first. */
public final class SortByTrending extends TieBreakingSort {

    @Override
    public boolean usesPreviousPeriod() {
        // Trending needs last period's units to work out the change.
        return true;
    }

    @Override
    protected int primary(ItemSalesTotal a, ItemSalesTotal b) {
        // Biggest rise first: change = units this period minus units last period.
        // A drop is negative, so falling items go to the bottom.
        return Integer.compare(change(b), change(a));
    }

    @Override
    protected int secondary(ItemSalesTotal a, ItemSalesTotal b) {
        // Same change: more units this period first.
        return Integer.compare(b.getUnitsSold(), a.getUnitsSold());
    }

    /** How many more units sold this period than last period (negative if fewer). */
    private static int change(ItemSalesTotal item) {
        return item.getUnitsSold() - item.getPreviousUnitsSold();
    }
}
