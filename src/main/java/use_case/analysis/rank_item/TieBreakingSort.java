package use_case.analysis.rank_item;

/**
 * The steps every ranking follows (Template Method pattern): compare the main number, then a
 * second number if the first is tied, then the item ID if both are tied. The steps and their order
 * live here, in a final method; each sort only fills in which numbers it compares.
 */
public abstract class TieBreakingSort implements SortRanking {

    /**
     * The template method. It is final, so no sort can change the order of the steps or skip the
     * item-ID step that stops two different items from ever counting as equal.
     */
    @Override
    public final int compare(ItemSalesTotal a, ItemSalesTotal b) {
        int byPrimary = primary(a, b);
        if (byPrimary != 0) {
            return byPrimary;
        }
        int bySecondary = secondary(a, b);
        if (bySecondary != 0) {
            return bySecondary;
        }
        // Still tied: item ID, so the order never changes between refreshes.
        return a.getItemId().compareTo(b.getItemId());
    }

    /** Step 1: the number this ranking is about. Negative means a comes first. */
    protected abstract int primary(ItemSalesTotal a, ItemSalesTotal b);

    /** Step 2: the number that breaks a tie in step 1. Negative means a comes first. */
    protected abstract int secondary(ItemSalesTotal a, ItemSalesTotal b);
}
