package use_case.analysis.rank_item;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** The ranking result sent to the presenter: every item's totals, already in ranked order. */
public final class RankItemOutputData {
    private final List<ItemSalesTotal> items;

    public RankItemOutputData(List<ItemSalesTotal> items) {
        // Keep a read-only copy so the ranking can't change after it is sent.
        this.items = Collections.unmodifiableList(new ArrayList<>(items));
    }

    /** The items, first place first. Empty when nothing sold in the period. */
    public List<ItemSalesTotal> getItems() { return items; }
}
