package use_case.analysis;

import entity.CompletedSale;
import entity.SaleLine;
import java.time.Instant;
import java.util.Collections;
import java.util.List;
import org.junit.jupiter.api.Test;
import use_case.shared.DataAccessException;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class RankItemInteractorTest {

    @Test
    void emptyDatabaseGivesAFailView() {
        // A fake DAO that has no sales at all.
        RankItemDataAccessInterface emptyDatabase = (truckId, start, end) -> Collections.emptyList();
        RecordingPresenter presenter = new RecordingPresenter();

        new RankItemInteractor(emptyDatabase, presenter).execute(input(new SortByUnits()));

        assertEquals(0, presenter.successCalls);
        assertEquals(1, presenter.failCalls);
        assertEquals("No sales to rank in this period.", presenter.error);
        assertNull(presenter.result);
    }

    @Test
    void noSalesThisPeriodFailsEvenIfLastPeriodHadSales() {
        // Units sold only looks at this period, so last period's sales don't help.
        RankItemDataAccessInterface lastPeriodOnly = periods(Collections.emptyList(), oneTacoSale());
        RecordingPresenter presenter = new RecordingPresenter();

        new RankItemInteractor(lastPeriodOnly, presenter).execute(input(new SortByUnits()));

        assertEquals(1, presenter.failCalls);
        assertEquals("No sales to rank in this period.", presenter.error);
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
    void trendingWithNoPreviousSalesGivesItsOwnFailView() {
        RankItemDataAccessInterface thisPeriodOnly = periods(oneTacoSale(), Collections.emptyList());
        RecordingPresenter presenter = new RecordingPresenter();

        new RankItemInteractor(thisPeriodOnly, presenter).execute(input(new SortByTrending()));

        assertEquals(0, presenter.successCalls);
        assertEquals(1, presenter.failCalls);
        assertEquals("There is no previous data to compare to.", presenter.error);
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
