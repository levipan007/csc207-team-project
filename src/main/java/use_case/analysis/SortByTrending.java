package use_case.analysis;

/** Sort key "trending": biggest rise in units sold compared with the previous period first. */
public final class SortByTrending implements SortRanking {

    @Override
    public int compare(ItemSalesTotal a, ItemSalesTotal b) {
        // TODO: larger (unitsSold - previousUnitsSold) first; ties -> more units first -> item ID.
        return 0;
    }
}
