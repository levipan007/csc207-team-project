package use_case.analysis;

/** Sort key "revenue": most revenue first. */
public final class SortByRevenue implements SortRanking {

    @Override
    public int compare(ItemSalesTotal a, ItemSalesTotal b) {
        // TODO: more revenue first; ties -> more units first -> item ID.
        return 0;
    }
}
