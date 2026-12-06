package use_case.analysis.weekly_earnings;

import entity.CompletedSale;
import entity.SaleLine;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import org.junit.jupiter.api.Test;
import use_case.shared.DataAccessException;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class WeeklyEarningsInteractorTest {
    private static final ZoneId TORONTO = ZoneId.of("America/Toronto");
    /**
     * "Now" in every test: Wednesday Dec 2, 2026, noon in Toronto. This week is Mon Nov 30 - Sun Dec 6.
     * The clock is set to Toronto time so the tests give the same result on any computer.
     */
    private static final Clock WEDNESDAY = Clock.fixed(toronto(2026, 12, 2, 12, 0), TORONTO);
    private static final LocalDate THIS_MONDAY = LocalDate.of(2026, 11, 30);

    @Test
    void invalidWeekGivesAFailViewWithoutLoadingSales() {
        int[] daoCalls = {0};
        WeeklyEarningsDataAccessInterface countingDatabase = (truckId, start, end) -> {
            daoCalls[0]++;
            return Collections.emptyList();
        };
        RecordingPresenter presenter = new RecordingPresenter();

        new WeeklyEarningsInteractor(countingDatabase, presenter, WEDNESDAY)
                .execute(new WeeklyEarningsInputData("truck-1", -1));

        assertEquals(0, presenter.successCalls);
        assertEquals(1, presenter.failCalls);
        assertEquals("Choose a valid week.", presenter.error);
        assertEquals(0, daoCalls[0]);
    }

    @Test
    void asksForTheChosenMondayToMondayWeekThenTheWeekBefore() {
        List<String> truckIds = new ArrayList<>();
        List<Instant> starts = new ArrayList<>();
        List<Instant> ends = new ArrayList<>();
        WeeklyEarningsDataAccessInterface recordingDatabase = (truckId, start, end) -> {
            truckIds.add(truckId);
            starts.add(start);
            ends.add(end);
            return Collections.emptyList();
        };

        new WeeklyEarningsInteractor(recordingDatabase, new RecordingPresenter(), WEDNESDAY)
                .execute(new WeeklyEarningsInputData("truck-1", 0));

        assertEquals(List.of("truck-1", "truck-1"), truckIds);
        // This week: Monday Nov 30 00:00 to Monday Dec 7 00:00, Toronto time.
        assertEquals(toronto(2026, 11, 30, 0, 0), starts.get(0));
        assertEquals(toronto(2026, 12, 7, 0, 0), ends.get(0));
        // The week before ends exactly where this one starts.
        assertEquals(toronto(2026, 11, 23, 0, 0), starts.get(1));
        assertEquals(toronto(2026, 11, 30, 0, 0), ends.get(1));
    }

    @Test
    void weeksAgoMovesTheWholeReportBack() {
        List<Instant> starts = new ArrayList<>();
        WeeklyEarningsDataAccessInterface recordingDatabase = (truckId, start, end) -> {
            starts.add(start);
            return Collections.emptyList();
        };
        RecordingPresenter presenter = new RecordingPresenter();

        new WeeklyEarningsInteractor(recordingDatabase, presenter, WEDNESDAY)
                .execute(new WeeklyEarningsInputData("truck-1", 2));

        // Two weeks before Nov 30 is Nov 16.
        assertEquals(toronto(2026, 11, 16, 0, 0), starts.get(0));
        assertEquals(LocalDate.of(2026, 11, 16), presenter.result.getWeekStart());
    }

    @Test
    void addsUpEachDaysSalesInTheClocksTimeZone() {
        List<CompletedSale> thisWeek = List.of(
                sale("mon-1", toronto(2026, 11, 30, 12, 0), 1000),
                sale("mon-2", toronto(2026, 11, 30, 18, 0), 500),
                sale("wed", toronto(2026, 12, 2, 9, 0), 2000),
                // 11:30 pm Sunday on a Toronto clock is already Monday in UTC: it must count as Sunday.
                sale("sun-late", toronto(2026, 12, 6, 23, 30), 750));
        RecordingPresenter presenter = new RecordingPresenter();

        new WeeklyEarningsInteractor(weeks(thisWeek, Collections.emptyList()), presenter, WEDNESDAY)
                .execute(new WeeklyEarningsInputData("truck-1", 0));

        assertEquals(1, presenter.successCalls);
        WeeklyEarningsOutputData result = presenter.result;
        assertEquals(THIS_MONDAY, result.getWeekStart());
        List<DailyEarnings> days = result.getDays();
        assertEquals(7, days.size());
        long[] expected = {1500, 0, 2000, 0, 0, 0, 750};
        for (int index = 0; index < 7; index++) {
            assertEquals(THIS_MONDAY.plusDays(index), days.get(index).getDate());
            assertEquals(expected[index], days.get(index).getRevenueCents());
        }
        assertEquals(4250, result.getTotalCents());
    }

    @Test
    void aWeekWithNoSalesIsAReportOfZerosNotAFailure() {
        RecordingPresenter presenter = new RecordingPresenter();

        new WeeklyEarningsInteractor(weeks(Collections.emptyList(), Collections.emptyList()), presenter, WEDNESDAY)
                .execute(new WeeklyEarningsInputData("truck-1", 0));

        assertEquals(1, presenter.successCalls);
        assertEquals(0, presenter.failCalls);
        assertEquals(7, presenter.result.getDays().size());
        for (DailyEarnings day : presenter.result.getDays()) {
            assertEquals(0, day.getRevenueCents());
        }
        assertEquals(0, presenter.result.getTotalCents());
        assertFalse(presenter.result.hasPreviousWeek());
    }

    @Test
    void comparesWithTheWeekBeforeWhenItEarnedSomething() {
        // Last week $50.00, this week $60.00: up $10.00, which is 20%.
        RecordingPresenter presenter = new RecordingPresenter();

        new WeeklyEarningsInteractor(weeks(
                List.of(sale("now", toronto(2026, 12, 1, 12, 0), 6000)),
                List.of(sale("before", toronto(2026, 11, 24, 12, 0), 5000))), presenter, WEDNESDAY)
                .execute(new WeeklyEarningsInputData("truck-1", 0));

        assertTrue(presenter.result.hasPreviousWeek());
        assertEquals(1000, presenter.result.getChangeCents());
        assertEquals(20, presenter.result.getChangePercent());
    }

    @Test
    void aDropGivesANegativeChangeRoundedToAWholePercent() {
        // Last week $30.00, this week $20.00: down $10.00, which is 33.3%, shown as -33%.
        RecordingPresenter presenter = new RecordingPresenter();

        new WeeklyEarningsInteractor(weeks(
                List.of(sale("now", toronto(2026, 12, 1, 12, 0), 2000)),
                List.of(sale("before", toronto(2026, 11, 24, 12, 0), 3000))), presenter, WEDNESDAY)
                .execute(new WeeklyEarningsInputData("truck-1", 0));

        assertEquals(-1000, presenter.result.getChangeCents());
        assertEquals(-33, presenter.result.getChangePercent());
    }

    @Test
    void aWeekBeforeThatEarnedNothingMeansNoPriorData() {
        // A free item was "sold" last week: there were sales, but $0 to compare to.
        RecordingPresenter presenter = new RecordingPresenter();

        new WeeklyEarningsInteractor(weeks(
                List.of(sale("now", toronto(2026, 12, 1, 12, 0), 2000)),
                List.of(sale("free", toronto(2026, 11, 24, 12, 0), 0))), presenter, WEDNESDAY)
                .execute(new WeeklyEarningsInputData("truck-1", 0));

        assertEquals(1, presenter.successCalls);
        assertFalse(presenter.result.hasPreviousWeek());
        assertEquals(0, presenter.result.getChangeCents());
        assertEquals(0, presenter.result.getChangePercent());
    }

    @Test
    void dataAccessExceptionGivesAFailViewWithItsMessage() {
        WeeklyEarningsDataAccessInterface brokenDatabase = (truckId, start, end) -> {
            throw new DataAccessException("Sales could not be loaded.");
        };
        RecordingPresenter presenter = new RecordingPresenter();

        new WeeklyEarningsInteractor(brokenDatabase, presenter, WEDNESDAY)
                .execute(new WeeklyEarningsInputData("truck-1", 0));

        assertEquals(0, presenter.successCalls);
        assertEquals(1, presenter.failCalls);
        assertEquals("Sales could not be loaded.", presenter.error);
        assertNull(presenter.result);
    }

    /** The instant of this Toronto local time. */
    private static Instant toronto(int year, int month, int day, int hour, int minute) {
        return LocalDateTime.of(year, month, day, hour, minute).atZone(TORONTO).toInstant();
    }

    /** A one-line sale at this instant worth this many cents. */
    private static CompletedSale sale(String id, Instant completedAt, long cents) {
        return new CompletedSale(id, "truck-1", completedAt, List.of(new SaleLine("taco", "Taco", cents, 1)));
    }

    /**
     * A fake DAO for two weeks. The interactor asks for the chosen week first and the
     * week before second, so the first call gets current and the second gets previous.
     */
    private static WeeklyEarningsDataAccessInterface weeks(List<CompletedSale> current, List<CompletedSale> previous) {
        int[] calls = {0};
        return (truckId, start, end) -> {
            calls[0]++;
            if (calls[0] == 1) {
                return current;
            }
            return previous;
        };
    }

    /** A fake presenter that remembers what the interactor sent it. */
    private static final class RecordingPresenter implements WeeklyEarningsOutputBoundary {
        private int successCalls;
        private int failCalls;
        private WeeklyEarningsOutputData result;
        private String error;

        @Override
        public void prepareSuccessView(WeeklyEarningsOutputData outputData) {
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
