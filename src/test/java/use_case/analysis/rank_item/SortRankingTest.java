package use_case.analysis.rank_item;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests each SortRanking strategy at every level of its comparison:
 * the main rule decides, the main rule ties and the second rule decides,
 * and both tie so the item ID decides.
 * A negative compare result means the first item ranks higher.
 */
class SortRankingTest {

    /** Builds an item total with only the numbers the sorts look at. */
    private static ItemSalesTotal item(String id, int units, long revenueCents, int previousUnits) {
        return new ItemSalesTotal(id, "Item " + id, units, revenueCents, previousUnits);
    }

    // ---- SortByUnits: most units, then most revenue, then item ID ----

    @Test
    void unitsPutsMoreUnitsFirst() {
        ItemSalesTotal more = item("a", 10, 100, 0);
        ItemSalesTotal fewer = item("b", 5, 900, 0);
        assertTrue(new SortByUnits().compare(more, fewer) < 0);
        assertTrue(new SortByUnits().compare(fewer, more) > 0);
    }

    @Test
    void unitsWithSameUnitsPutsMoreRevenueFirst() {
        ItemSalesTotal richer = item("a", 5, 900, 0);
        ItemSalesTotal poorer = item("b", 5, 100, 0);
        assertTrue(new SortByUnits().compare(richer, poorer) < 0);
        assertTrue(new SortByUnits().compare(poorer, richer) > 0);
    }

    @Test
    void unitsStillTiedOrdersByItemId() {
        ItemSalesTotal first = item("a", 5, 100, 0);
        ItemSalesTotal second = item("b", 5, 100, 0);
        assertTrue(new SortByUnits().compare(first, second) < 0);
        assertTrue(new SortByUnits().compare(second, first) > 0);
    }

    // ---- SortByRevenue: most revenue, then most units, then item ID ----

    @Test
    void revenuePutsMoreRevenueFirst() {
        ItemSalesTotal richer = item("a", 1, 900, 0);
        ItemSalesTotal poorer = item("b", 10, 100, 0);
        assertTrue(new SortByRevenue().compare(richer, poorer) < 0);
        assertTrue(new SortByRevenue().compare(poorer, richer) > 0);
    }

    @Test
    void revenueWithSameRevenuePutsMoreUnitsFirst() {
        ItemSalesTotal more = item("a", 10, 500, 0);
        ItemSalesTotal fewer = item("b", 5, 500, 0);
        assertTrue(new SortByRevenue().compare(more, fewer) < 0);
        assertTrue(new SortByRevenue().compare(fewer, more) > 0);
    }

    @Test
    void revenueStillTiedOrdersByItemId() {
        ItemSalesTotal first = item("a", 5, 500, 0);
        ItemSalesTotal second = item("b", 5, 500, 0);
        assertTrue(new SortByRevenue().compare(first, second) < 0);
        assertTrue(new SortByRevenue().compare(second, first) > 0);
    }

    // ---- SortByLeastSold: fewest units, then least revenue, then item ID ----

    @Test
    void leastSoldPutsFewerUnitsFirst() {
        ItemSalesTotal fewer = item("a", 2, 900, 0);
        ItemSalesTotal more = item("b", 8, 100, 0);
        assertTrue(new SortByLeastSold().compare(fewer, more) < 0);
        assertTrue(new SortByLeastSold().compare(more, fewer) > 0);
    }

    @Test
    void leastSoldWithSameUnitsPutsLessRevenueFirst() {
        ItemSalesTotal poorer = item("a", 5, 100, 0);
        ItemSalesTotal richer = item("b", 5, 900, 0);
        assertTrue(new SortByLeastSold().compare(poorer, richer) < 0);
        assertTrue(new SortByLeastSold().compare(richer, poorer) > 0);
    }

    @Test
    void leastSoldStillTiedOrdersByItemId() {
        ItemSalesTotal first = item("a", 5, 100, 0);
        ItemSalesTotal second = item("b", 5, 100, 0);
        assertTrue(new SortByLeastSold().compare(first, second) < 0);
        assertTrue(new SortByLeastSold().compare(second, first) > 0);
    }

    // ---- SortByTrending: biggest rise, then most units now, then item ID ----

    @Test
    void trendingPutsBiggerRiseFirst() {
        // a rose by 6 (2 -> 8); b rose by 1 (9 -> 10), even though b sells more now.
        ItemSalesTotal rising = item("a", 8, 100, 2);
        ItemSalesTotal steady = item("b", 10, 100, 9);
        assertTrue(new SortByTrending().compare(rising, steady) < 0);
        assertTrue(new SortByTrending().compare(steady, rising) > 0);
    }

    @Test
    void trendingPutsDropsBelowRises() {
        // a dropped by 4 (7 -> 3), so it goes under b, which rose by 1.
        ItemSalesTotal dropping = item("a", 3, 100, 7);
        ItemSalesTotal rising = item("b", 2, 100, 1);
        assertTrue(new SortByTrending().compare(rising, dropping) < 0);
        assertTrue(new SortByTrending().compare(dropping, rising) > 0);
    }

    @Test
    void trendingWithSameRisePutsMoreUnitsFirst() {
        // Both rose by 2.
        ItemSalesTotal more = item("a", 5, 100, 3);
        ItemSalesTotal fewer = item("b", 4, 100, 2);
        assertTrue(new SortByTrending().compare(more, fewer) < 0);
        assertTrue(new SortByTrending().compare(fewer, more) > 0);
    }

    @Test
    void trendingStillTiedOrdersByItemId() {
        ItemSalesTotal first = item("a", 5, 100, 3);
        ItemSalesTotal second = item("b", 5, 100, 3);
        assertTrue(new SortByTrending().compare(first, second) < 0);
        assertTrue(new SortByTrending().compare(second, first) > 0);
    }

    // ---- Which sorts need the previous period ----

    @Test
    void onlyTrendingUsesThePreviousPeriod() {
        assertTrue(new SortByTrending().usesPreviousPeriod());
        assertFalse(new SortByUnits().usesPreviousPeriod());
        assertFalse(new SortByRevenue().usesPreviousPeriod());
        assertFalse(new SortByLeastSold().usesPreviousPeriod());
    }

    // ---- Template Method: every sort follows TieBreakingSort's steps ----

    @Test
    void everySortFollowsTheTieBreakingStepsSoDifferentItemsNeverCountAsEqual() {
        // Same numbers everywhere, different IDs: only the template's final step can separate them.
        ItemSalesTotal first = item("a", 5, 100, 3);
        ItemSalesTotal second = item("b", 5, 100, 3);
        SortRanking[] sorts = {new SortByUnits(), new SortByRevenue(), new SortByLeastSold(), new SortByTrending()};
        for (SortRanking sort : sorts) {
            assertTrue(sort instanceof TieBreakingSort, sort.getClass().getSimpleName());
            assertTrue(sort.compare(first, second) < 0, sort.getClass().getSimpleName());
            assertTrue(sort.compare(second, first) > 0, sort.getClass().getSimpleName());
        }
    }
}
