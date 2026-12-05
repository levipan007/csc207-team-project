package interface_adapter.analysis.weekly_earnings;

import interface_adapter.session.CurrentSession;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.Test;
import use_case.analysis.weekly_earnings.DailyEarnings;
import use_case.analysis.weekly_earnings.WeeklyEarningsInputData;
import use_case.analysis.weekly_earnings.WeeklyEarningsOutputData;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Tests the Weekly earnings controller, presenter and view model. */
class WeeklyEarningsAdaptersTest {
    private static final LocalDate MONDAY = LocalDate.of(2026, 11, 30);

    // ---- Controller ----

    @Test
    void controllerSendsTheLoggedInTruckAndChosenWeek() {
        AtomicReference<WeeklyEarningsInputData> received = new AtomicReference<>();
        CurrentSession session = new CurrentSession();
        session.logIn("owner-A", "truck-A");
        WeeklyEarningsController controller = new WeeklyEarningsController(received::set, session);

        controller.execute(2);

        assertEquals("truck-A", received.get().getTruckId());
        assertEquals(2, received.get().getWeeksAgo());
    }

    // ---- Presenter ----

    @Test
    void successFormatsTheWeekDaysTotalAndARise() {
        WeeklyEarningsViewModel model = new WeeklyEarningsViewModel();
        AtomicInteger notifications = new AtomicInteger();
        model.addListener(notifications::incrementAndGet);

        new WeeklyEarningsPresenter(model).prepareSuccessView(report(true, 4250, 20));

        WeeklyEarningsState state = model.getState();
        assertEquals("Mon Nov 30 – Sun Dec 6, 2026", state.getWeekLabel());
        assertEquals(7, state.getRows().size());
        assertEquals("Mon Nov 30", state.getRows().get(0).getDay());
        assertEquals("$120.00", state.getRows().get(0).getRevenue());
        assertEquals("Sun Dec 6", state.getRows().get(6).getDay());
        // Cents under ten still get two digits.
        assertEquals("$0.07", state.getRows().get(6).getRevenue());
        assertEquals("$120.07", state.getTotal());
        assertEquals("+$42.50 (+20%)", state.getChange());
        assertEquals("", state.getMessage());
        assertFalse(state.isError());
        assertEquals(1, notifications.get());
    }

    @Test
    void aDropShowsAMinusSignOnBothNumbers() {
        WeeklyEarningsViewModel model = new WeeklyEarningsViewModel();

        new WeeklyEarningsPresenter(model).prepareSuccessView(report(true, -1000, -33));

        assertEquals("-$10.00 (-33%)", model.getState().getChange());
    }

    @Test
    void noChangeShowsZero() {
        WeeklyEarningsViewModel model = new WeeklyEarningsViewModel();

        new WeeklyEarningsPresenter(model).prepareSuccessView(report(true, 0, 0));

        assertEquals("$0.00 (0%)", model.getState().getChange());
    }

    @Test
    void noPreviousWeekShowsNoPriorData() {
        WeeklyEarningsViewModel model = new WeeklyEarningsViewModel();

        new WeeklyEarningsPresenter(model).prepareSuccessView(report(false, 0, 0));

        assertEquals("No prior data", model.getState().getChange());
    }

    @Test
    void failureShowsTheErrorButKeepsTheLastReport() {
        WeeklyEarningsViewModel model = new WeeklyEarningsViewModel();
        AtomicInteger notifications = new AtomicInteger();
        model.addListener(notifications::incrementAndGet);
        WeeklyEarningsPresenter presenter = new WeeklyEarningsPresenter(model);
        presenter.prepareSuccessView(report(true, 4250, 20));

        presenter.prepareFailView("Sales could not be loaded.");

        assertTrue(model.getState().isError());
        assertEquals("Sales could not be loaded.", model.getState().getMessage());
        assertEquals(7, model.getState().getRows().size());
        assertEquals("$120.07", model.getState().getTotal());
        assertEquals(2, notifications.get());
    }

    @Test
    void aLaterSuccessClearsTheEarlierError() {
        WeeklyEarningsViewModel model = new WeeklyEarningsViewModel();
        WeeklyEarningsPresenter presenter = new WeeklyEarningsPresenter(model);
        presenter.prepareFailView("Choose a valid week.");

        presenter.prepareSuccessView(report(false, 0, 0));

        assertFalse(model.getState().isError());
        assertEquals("", model.getState().getMessage());
    }

    // ---- View model and state ----

    @Test
    void viewModelNotifiesEveryListenerUntilItIsRemoved() {
        WeeklyEarningsViewModel model = new WeeklyEarningsViewModel();
        AtomicInteger first = new AtomicInteger();
        AtomicInteger second = new AtomicInteger();
        WeeklyEarningsViewModelListener firstListener = first::incrementAndGet;
        model.addListener(firstListener);
        model.addListener(second::incrementAndGet);

        model.notifyStateChanged();
        model.removeListener(firstListener);
        model.notifyStateChanged();

        assertEquals(1, first.get());
        assertEquals(2, second.get());
    }

    @Test
    void aListenerCanRemoveItselfWhileBeingNotified() {
        WeeklyEarningsViewModel model = new WeeklyEarningsViewModel();
        AtomicInteger calls = new AtomicInteger();
        model.addListener(new WeeklyEarningsViewModelListener() {
            @Override
            public void stateChanged() {
                calls.incrementAndGet();
                model.removeListener(this);
            }
        });
        model.addListener(calls::incrementAndGet);

        model.notifyStateChanged();
        model.notifyStateChanged();

        // First round: both listeners. Second round: only the one that stayed.
        assertEquals(3, calls.get());
    }

    @Test
    void viewModelCanSwapInANewStateAndRejectsNull() {
        WeeklyEarningsViewModel model = new WeeklyEarningsViewModel();
        WeeklyEarningsState replacement = new WeeklyEarningsState();

        model.setState(replacement);

        assertSame(replacement, model.getState());
        assertThrows(NullPointerException.class, () -> model.setState(null));
        assertThrows(NullPointerException.class, () -> model.addListener(null));
    }

    @Test
    void stateKeepsAReadOnlyCopyOfTheRows() {
        WeeklyEarningsState state = new WeeklyEarningsState();
        List<WeeklyEarningsRow> rows = new ArrayList<>();
        rows.add(new WeeklyEarningsRow("Mon Nov 30", "$120.00"));

        state.setReport("week", rows, "$120.00", "No prior data");
        rows.clear();

        assertEquals(1, state.getRows().size());
        assertThrows(UnsupportedOperationException.class, () -> state.getRows().clear());
    }

    @Test
    void stateTreatsANullMessageAsEmpty() {
        WeeklyEarningsState state = new WeeklyEarningsState();

        state.fail(null);
        assertEquals("", state.getMessage());
        assertTrue(state.isError());

        state.succeed(null);
        assertEquals("", state.getMessage());
        assertFalse(state.isError());
    }

    /** A week starting Mon Nov 30: $120.00 on Monday, 7 cents on Sunday, nothing in between. */
    private static WeeklyEarningsOutputData report(boolean hasPreviousWeek, long changeCents, int changePercent) {
        List<DailyEarnings> days = new ArrayList<>();
        for (int index = 0; index < 7; index++) {
            days.add(new DailyEarnings(MONDAY.plusDays(index), 0));
        }
        days.set(0, new DailyEarnings(MONDAY, 12000));
        days.set(6, new DailyEarnings(MONDAY.plusDays(6), 7));
        return new WeeklyEarningsOutputData(MONDAY, days, 12007, hasPreviousWeek, changeCents, changePercent);
    }
}
