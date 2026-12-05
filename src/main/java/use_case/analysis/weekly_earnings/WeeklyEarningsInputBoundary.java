package use_case.analysis.weekly_earnings;

/** Input boundary for the weekly earnings use case. */
public interface WeeklyEarningsInputBoundary {
    void execute(WeeklyEarningsInputData inputData);
}
