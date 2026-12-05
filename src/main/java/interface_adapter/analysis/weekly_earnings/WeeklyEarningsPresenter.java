package interface_adapter.analysis.weekly_earnings;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import use_case.analysis.weekly_earnings.DailyEarnings;
import use_case.analysis.weekly_earnings.WeeklyEarningsOutputBoundary;
import use_case.analysis.weekly_earnings.WeeklyEarningsOutputData;

/** Presents weekly earnings: turns the numbers into text for the screen. */
public final class WeeklyEarningsPresenter implements WeeklyEarningsOutputBoundary {
    private static final DateTimeFormatter DAY = DateTimeFormatter.ofPattern("EEE MMM d", Locale.ENGLISH);
    private static final DateTimeFormatter YEAR = DateTimeFormatter.ofPattern("yyyy", Locale.ENGLISH);

    private final WeeklyEarningsViewModel viewModel;

    public WeeklyEarningsPresenter(WeeklyEarningsViewModel viewModel) {
        this.viewModel = viewModel;
    }

    @Override
    public void prepareSuccessView(WeeklyEarningsOutputData outputData) {
        // One row per day, e.g. "Mon Nov 30" and "$120.00".
        final List<WeeklyEarningsRow> rows = new ArrayList<>();
        for (DailyEarnings day : outputData.getDays()) {
            rows.add(new WeeklyEarningsRow(DAY.format(day.getDate()), formatDollars(day.getRevenueCents())));
        }

        // e.g. "Mon Nov 30 – Sun Dec 6, 2026"
        final LocalDate monday = outputData.getWeekStart();
        final LocalDate sunday = monday.plusDays(6);
        final String weekLabel = DAY.format(monday) + " – " + DAY.format(sunday) + ", " + YEAR.format(sunday);

        final String change;
        if (outputData.hasPreviousWeek()) {
            change = formatChange(outputData.getChangeCents(), outputData.getChangePercent());
        }
        else {
            change = "No prior data";
        }

        final WeeklyEarningsState state = viewModel.getState();
        state.setReport(weekLabel, rows, formatDollars(outputData.getTotalCents()), change);
        state.succeed("");
        viewModel.notifyStateChanged();
    }

    @Override
    public void prepareFailView(String errorMessage) {
        // Store the error (the last report stays), then tell the view to redraw.
        final WeeklyEarningsState state = viewModel.getState();
        state.fail(errorMessage);
        viewModel.notifyStateChanged();
    }

    /** Turns cents into dollars for the screen, e.g. 2850 becomes "$28.50". */
    private static String formatDollars(long cents) {
        return String.format("$%d.%02d", cents / 100, cents % 100);
    }

    /** e.g. "+$42.50 (+7%)", "-$10.00 (-3%)" or "$0.00 (0%)". */
    private static String formatChange(long changeCents, int changePercent) {
        if (changeCents > 0) {
            return "+" + formatDollars(changeCents) + " (+" + changePercent + "%)";
        }
        if (changeCents < 0) {
            return "-" + formatDollars(-changeCents) + " (" + changePercent + "%)";
        }
        return formatDollars(0) + " (0%)";
    }
}
