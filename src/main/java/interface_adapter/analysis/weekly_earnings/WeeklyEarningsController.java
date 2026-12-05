package interface_adapter.analysis.weekly_earnings;

import interface_adapter.session.CurrentSession;
import use_case.analysis.weekly_earnings.WeeklyEarningsInputBoundary;
import use_case.analysis.weekly_earnings.WeeklyEarningsInputData;

/** Passes weekly earnings requests from the view to the use case. */
public final class WeeklyEarningsController {
    private final WeeklyEarningsInputBoundary interactor;
    private final CurrentSession session;

    public WeeklyEarningsController(WeeklyEarningsInputBoundary interactor, CurrentSession session) {
        this.interactor = interactor;
        this.session = session;
    }

    /** Asks for the report of the week this many weeks ago (0 is this week). */
    public void execute(int weeksAgo) {
        interactor.execute(new WeeklyEarningsInputData(session.getTruckId(), weeksAgo));
    }
}
