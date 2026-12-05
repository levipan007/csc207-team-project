package use_case.analysis.rank_item;

/** Sort key "trending": biggest rise in units sold compared with the previous period first. */
public final class SortByTrending implements SortRanking {

    @Override
    public boolean usesPreviousPeriod() {
        // Trending needs last period's units to work out the change.
        return true;
    }

    @Override
    public int compare(ItemSalesTotal a, ItemSalesTotal b) {
        // Biggest rise first: change = units this period minus units last period.
        // A drop is negative, so falling items go to the bottom.
        int byChange = Integer.compare(change(b), change(a));
        if (byChange != 0) {
            return byChange;
        }
        // Same change: more units this period first.
        int byUnits = Integer.compare(b.getUnitsSold(), a.getUnitsSold());
        if (byUnits != 0) {
            return byUnits;
        }
        // Still tied: item ID, so two different items never count as equal.
        return a.getItemId().compareTo(b.getItemId());
    }

    /** How many more units sold this period than last period (negative if fewer). */
    private static int change(ItemSalesTotal item) {
        return item.getUnitsSold() - item.getPreviousUnitsSold();
    }
}
