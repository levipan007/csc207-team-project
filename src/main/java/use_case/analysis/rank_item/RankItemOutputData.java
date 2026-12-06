package use_case.analysis.rank_item;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** The ranking result sent to the presenter: every item's totals, already in ranked order. */
public final class RankItemOutputData {
    private final List<ItemSalesTotal> items;
    private final boolean missingPreviousPeriod;

    public RankItemOutputData(List<ItemSalesTotal> items) {
        this(items, false);
    }

    /**
     * Use missingPreviousPeriod = true (with no items) when the sort compares with the previous
     * period but nothing sold then, so the presenter can say why the ranking is empty.
     */
    public RankItemOutputData(List<ItemSalesTotal> items, boolean missingPreviousPeriod) {
        // Keep a read-only copy so the ranking can't change after it is sent.
        this.items = Collections.unmodifiableList(new ArrayList<>(items));
        this.missingPreviousPeriod = missingPreviousPeriod;
    }

    /** The items, first place first. Empty when there is nothing to rank. */
    public List<ItemSalesTotal> getItems() { return items; }

    /** Whether the ranking is empty because there was no previous period to compare with. */
    public boolean isMissingPreviousPeriod() { return missingPreviousPeriod; }
}
