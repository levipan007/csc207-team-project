package interface_adapter.analysis.rank_item;

import use_case.analysis.rank_item.SortByLeastSold;
import use_case.analysis.rank_item.SortByRevenue;
import use_case.analysis.rank_item.SortByTrending;
import use_case.analysis.rank_item.SortByUnits;
import use_case.analysis.rank_item.SortRanking;

/**
 * Turns a sort key from the Analysis screen into the matching {@link SortRanking}
 * (Simple Factory). This is the only place that knows which sorts exist.
 */
public final class SortRankingFactory {

    private SortRankingFactory() {
    }

    /** Returns the sort for this key. Throws {@link IllegalArgumentException} for an unknown key. */
    public static SortRanking fromKey(String key) {
        if (key == null) {
            throw new IllegalArgumentException("A sort key is required.");
        }
        switch (key) {
            case "units":
                return new SortByUnits();
            case "revenue":
                return new SortByRevenue();
            case "least":
                return new SortByLeastSold();
            case "trending":
                return new SortByTrending();
            default:
                throw new IllegalArgumentException("Unknown sort: " + key);
        }
    }
}
