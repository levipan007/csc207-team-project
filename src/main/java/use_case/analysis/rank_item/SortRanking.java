package use_case.analysis.rank_item;

import java.util.Comparator;

/**
 * A way of ordering item sales totals into a ranking (Strategy pattern). Each implementation decides
 * which of two items comes first; the interactor sorts with whichever one it is given.
 */
public interface SortRanking extends Comparator<ItemSalesTotal> {
    /** Whether this ranking compares against the previous period. Most sorts don't. */
    default boolean usesPreviousPeriod() {
        return false;
    }
}
