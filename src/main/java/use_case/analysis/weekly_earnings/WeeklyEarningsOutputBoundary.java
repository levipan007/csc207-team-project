package use_case.analysis.weekly_earnings;

/** Output boundary for the weekly earnings use case. */
public interface WeeklyEarningsOutputBoundary {
    /** Shows the weekly report. */
    void prepareSuccessView(WeeklyEarningsOutputData outputData);

    /** Shows why the report could not be made. */
    void prepareFailView(String errorMessage);
}
