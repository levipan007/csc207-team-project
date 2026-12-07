package use_case.analysis.rank_item;

import entity.CompletedSale;
import entity.SaleLine;
import java.time.Instant;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import org.junit.jupiter.api.Test;
import use_case.shared.DataAccessException;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RankItemInteractorTest {

    @Test
    void emptyDatabaseGivesAnEmptyRanking() {
        // A fake DAO that has no sales at all. Nothing sold is a valid result, not an error.
        RankItemDataAccessInterface emptyDatabase = (truckId, start, end) -> Collections.emptyList();
        RecordingPresenter presenter = new RecordingPresenter();

        new RankItemInteractor(emptyDatabase, presenter).execute(input(new SortByUnits()));

        assertEquals(1, presenter.successCalls);
        assertEquals(0, presenter.failCalls);
        assertTrue(presenter.result.getItems().isEmpty());
        assertNull(presenter.error);
    }

    @Test
    void noSalesThisPeriodIsEmptyEvenIfLastPeriodHadSales() {
        // Units sold only looks at this period, so last period's taco must not show up with 0 units.
        RankItemDataAccessInterface lastPeriodOnly = periods(Collections.emptyList(), oneTacoSale());
        RecordingPresenter presenter = new RecordingPresenter();

        new RankItemInteractor(lastPeriodOnly, presenter).execute(input(new SortByUnits()));

        assertEquals(1, presenter.successCalls);
        assertEquals(0, presenter.failCalls);
        assertTrue(presenter.result.getItems().isEmpty());
    }

    @Test
    void nonTrendingSortsLeaveOutItemsSoldOnlyLastPeriod() {
        // This period: a taco. Last period: fries. Least sold would put fries first with 0 units
        // if they were included, but only trending compares with last period.
        List<CompletedSale> current = oneTacoSale();
        List<CompletedSale> previous = List.of(new CompletedSale("sale-0", "truck-1",
                Instant.now().minusSeconds(40 * 24 * 3600),
                List.of(new SaleLine("fries", "Fries", 400, 3))));
        RecordingPresenter presenter = new RecordingPresenter();

        new RankItemInteractor(periods(current, previous), presenter).execute(input(new SortByLeastSold()));

        assertEquals(1, presenter.successCalls);
        List<ItemSalesTotal> items = presenter.result.getItems();
        assertEquals(1, items.size());
        assertEquals("taco", items.get(0).getItemId());
    }

    @Test
    void noPreviousSalesIsFineForNonTrendingSorts() {
        RankItemDataAccessInterface thisPeriodOnly = periods(oneTacoSale(), Collections.emptyList());
        RecordingPresenter presenter = new RecordingPresenter();

        new RankItemInteractor(thisPeriodOnly, presenter).execute(input(new SortByUnits()));

        assertEquals(1, presenter.successCalls);
        assertEquals(0, presenter.failCalls);
        assertEquals(1, presenter.result.getItems().size());
    }

    @Test
    void trendingWithNoPreviousSalesGivesAnEmptyRankingThatSaysWhy() {
        // This period sold a taco, but there is nothing to compare it with.
        RankItemDataAccessInterface thisPeriodOnly = periods(oneTacoSale(), Collections.emptyList());
        RecordingPresenter presenter = new RecordingPresenter();

        new RankItemInteractor(thisPeriodOnly, presenter).execute(input(new SortByTrending()));

        assertEquals(1, presenter.successCalls);
        assertEquals(0, presenter.failCalls);
        assertTrue(presenter.result.getItems().isEmpty());
        assertTrue(presenter.result.isMissingPreviousPeriod());
    }

    @Test
    void ordinaryRankingsAreNotMarkedAsMissingThePreviousPeriod() {
        RecordingPresenter emptyPresenter = new RecordingPresenter();
        new RankItemInteractor((truckId, start, end) -> Collections.emptyList(), emptyPresenter)
                .execute(input(new SortByUnits()));
        assertFalse(emptyPresenter.result.isMissingPreviousPeriod());

        RecordingPresenter trendingPresenter = new RecordingPresenter();
        new RankItemInteractor(periods(oneTacoSale(), oneTacoSale()), trendingPresenter)
                .execute(input(new SortByTrending()));
        assertFalse(trendingPresenter.result.isMissingPreviousPeriod());
    }

    @Test
    void trendingWithPreviousSalesRanksBiggestRiseFirst() {
        // This period: 5 tacos, 3 burritos. Last period: 4 tacos, 2 nachos.
        // Changes: burrito +3 (0 -> 3), taco +1 (4 -> 5), nacho -2 (2 -> 0).
        List<CompletedSale> current = List.of(new CompletedSale("sale-1", "truck-1", Instant.now(),
                List.of(new SaleLine("taco", "Taco", 500, 5),
                        new SaleLine("burrito", "Burrito", 900, 3))));
        List<CompletedSale> previous = List.of(new CompletedSale("sale-0", "truck-1",
                Instant.now().minusSeconds(40 * 24 * 3600),
                List.of(new SaleLine("taco", "Taco", 500, 4),
                        new SaleLine("nacho", "Nachos", 700, 2))));
        RecordingPresenter presenter = new RecordingPresenter();

        new RankItemInteractor(periods(current, previous), presenter).execute(input(new SortByTrending()));

        assertEquals(1, presenter.successCalls);
        assertEquals(0, presenter.failCalls);
        List<ItemSalesTotal> items = presenter.result.getItems();
        // Biggest rise first; nachos only sold last period, so they show up dropping, last.
        assertEquals(List.of("burrito", "taco", "nacho"),
                List.of(items.get(0).getItemId(), items.get(1).getItemId(), items.get(2).getItemId()));
        // Burrito: new this period, so 0 units before.
        assertEquals(3, items.get(0).getUnitsSold());
        assertEquals(0, items.get(0).getPreviousUnitsSold());
        // Taco: counted in both periods separately.
        assertEquals(5, items.get(1).getUnitsSold());
        assertEquals(4, items.get(1).getPreviousUnitsSold());
        assertEquals(2500, items.get(1).getRevenueCents());
        // Nachos: 0 units and $0 now, 2 units last period.
        assertEquals("Nachos", items.get(2).getName());
        assertEquals(0, items.get(2).getUnitsSold());
        assertEquals(0, items.get(2).getRevenueCents());
        assertEquals(2, items.get(2).getPreviousUnitsSold());
    }

    @Test
    void dataAccessExceptionGivesAFailViewWithItsMessage() {
        // A fake DAO whose storage can't be read.
        RankItemDataAccessInterface brokenDatabase = (truckId, start, end) -> {
            throw new DataAccessException("Sales could not be loaded.");
        };
        RecordingPresenter presenter = new RecordingPresenter();

        new RankItemInteractor(brokenDatabase, presenter).execute(input(new SortByUnits()));

        assertEquals(0, presenter.successCalls);
        assertEquals(1, presenter.failCalls);
        assertEquals("Sales could not be loaded.", presenter.error);
    }

    @Test
    void invalidPeriodGivesAFailViewWithoutLoadingSales() {
        // A fake DAO that counts how often it is asked for sales.
        int[] daoCalls = {0};
        RankItemDataAccessInterface countingDatabase = (truckId, start, end) -> {
            daoCalls[0]++;
            return oneTacoSale();
        };
        RecordingPresenter presenter = new RecordingPresenter();

        new RankItemInteractor(countingDatabase, presenter)
                .execute(new RankItemInputData("truck-1", "abc", new SortByUnits()));

        assertEquals(0, presenter.successCalls);
        assertEquals(1, presenter.failCalls);
        assertEquals("Choose a valid time period.", presenter.error);
        // The interactor must stop before loading anything.
        assertEquals(0, daoCalls[0]);
    }

    @Test
    void zeroNegativeOrMissingPeriodsAreRejectedWithoutLoadingSales() {
        for (String badPeriod : new String[] {null, "P0D", "-P7D", "P1M-1D"}) {
            int[] daoCalls = {0};
            RecordingPresenter presenter = new RecordingPresenter();

            new RankItemInteractor((truckId, start, end) -> {
                daoCalls[0]++;
                return oneTacoSale();
            }, presenter).execute(new RankItemInputData("truck-1", badPeriod, new SortByUnits()));

            assertEquals("Choose a valid time period.", presenter.error, "period " + badPeriod);
            assertEquals(0, presenter.successCalls, "period " + badPeriod);
            assertEquals(0, daoCalls[0], "period " + badPeriod);
        }
    }

    @Test
    void missingOrBlankTruckIsRejectedWithoutLoadingSales() {
        for (String badTruck : new String[] {null, "", "   "}) {
            int[] daoCalls = {0};
            RecordingPresenter presenter = new RecordingPresenter();

            new RankItemInteractor((truckId, start, end) -> {
                daoCalls[0]++;
                return oneTacoSale();
            }, presenter).execute(new RankItemInputData(badTruck, "P7D", new SortByUnits()));

            assertEquals("Log in to a truck to rank its items.", presenter.error);
            assertEquals(0, daoCalls[0]);
        }
    }

    @Test
    void missingSortIsRejectedWithoutLoadingSales() {
        int[] daoCalls = {0};
        RecordingPresenter presenter = new RecordingPresenter();

        new RankItemInteractor((truckId, start, end) -> {
            daoCalls[0]++;
            return oneTacoSale();
        }, presenter).execute(new RankItemInputData("truck-1", "P7D", null));

        assertEquals("Choose how to sort the items.", presenter.error);
        assertEquals(0, daoCalls[0]);
    }

    @Test
    void totalsTooLargeToHoldGiveAFailViewInsteadOfCrashing() {
        // Two lines whose units add up past the largest int. SaleLine allows each one.
        List<CompletedSale> huge = List.of(new CompletedSale("sale-1", "truck-1", Instant.now(),
                List.of(new SaleLine("pop", "Pop", 0, Integer.MAX_VALUE), new SaleLine("pop", "Pop", 0, 1))));
        RecordingPresenter presenter = new RecordingPresenter();

        new RankItemInteractor((truckId, start, end) -> huge, presenter).execute(input(new SortByUnits()));

        assertEquals(0, presenter.successCalls);
        assertEquals("The sales totals are too large to show.", presenter.error);
    }

    @Test
    void nonTrendingSortsOnlyLoadThisPeriod() {
        // Units, revenue and least sold never use last period, so they don't ask for it
        // (and can't fail because of it).
        for (SortRanking sorting : new SortRanking[] {new SortByUnits(), new SortByRevenue(), new SortByLeastSold()}) {
            List<LocalDateTime> ends = new ArrayList<>();
            RecordingPresenter presenter = new RecordingPresenter();
            LocalDateTime before = LocalDateTime.now();

            new RankItemInteractor((truckId, start, end) -> {
                ends.add(end);
                return oneTacoSale();
            }, presenter).execute(input(sorting));

            assertEquals(1, ends.size());
            assertFalse(ends.get(0).isBefore(before));
            assertEquals(1, presenter.successCalls);
        }
    }

    @Test
    void validPeriodAsksForThisPeriodThenThePeriodBefore() {
        // A fake DAO that records the truck and dates of every request.
        List<String> truckIds = new ArrayList<>();
        List<LocalDateTime> starts = new ArrayList<>();
        List<LocalDateTime> ends = new ArrayList<>();
        RankItemDataAccessInterface recordingDatabase = (truckId, start, end) -> {
            truckIds.add(truckId);
            starts.add(start);
            ends.add(end);
            return oneTacoSale();
        };
        RecordingPresenter presenter = new RecordingPresenter();

        // Trending is the sort that compares with the period before, so it asks for both.
        LocalDateTime before = LocalDateTime.now();
        new RankItemInteractor(recordingDatabase, presenter).execute(input(new SortByTrending()));
        LocalDateTime after = LocalDateTime.now();

        assertEquals(1, presenter.successCalls);
        assertEquals(List.of("truck-1", "truck-1"), truckIds);
        // This period ends now (some time while execute ran) and starts one month earlier.
        assertFalse(ends.get(0).isBefore(before));
        assertFalse(ends.get(0).isAfter(after));
        assertEquals(ends.get(0).minusMonths(1), starts.get(0));
        // The previous period ends where this one starts and is also one month long.
        assertEquals(starts.get(0), ends.get(1));
        assertEquals(ends.get(1).minusMonths(1), starts.get(1));
    }

    /** One month of truck-1's sales, ranked with the given sort. */
    private static RankItemInputData input(SortRanking sorting) {
        return new RankItemInputData("truck-1", "P1M", sorting);
    }

    /**
     * A fake DAO for two periods. The interactor asks for this period first and the
     * previous period second, so the first call gets current and the second gets previous.
     */
    private static RankItemDataAccessInterface periods(List<CompletedSale> current, List<CompletedSale> previous) {
        int[] calls = {0};
        return (truckId, start, end) -> {
            calls[0]++;
            if (calls[0] == 1) {
                return current;
            }
            return previous;
        };
    }

    private static List<CompletedSale> oneTacoSale() {
        return List.of(new CompletedSale("sale-1", "truck-1", Instant.now(),
                List.of(new SaleLine("taco", "Taco", 500, 2))));
    }

    /** A fake presenter that remembers what the interactor sent it. */
    private static final class RecordingPresenter implements RankItemOutputBoundary {
        private int successCalls;
        private int failCalls;
        private RankItemOutputData result;
        private String error;

        @Override
        public void prepareSuccessView(RankItemOutputData outputData) {
            successCalls++;
            result = outputData;
        }

        @Override
        public void prepareFailView(String errorMessage) {
            failCalls++;
            error = errorMessage;
        }
    }
}
