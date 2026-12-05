package use_case.analysis.weekly_earnings;

import entity.CompletedSale;
import java.time.Clock;
import java.time.DayOfWeek;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.temporal.TemporalAdjusters;
import java.util.ArrayList;
import java.util.List;
import use_case.shared.DataAccessException;

/** Adds up a truck's revenue for each day of a Monday-to-Sunday week and compares it with the week before. */
public final class WeeklyEarningsInteractor implements WeeklyEarningsInputBoundary {
    /** Days are counted in Toronto time, the same as the sales summary, so both agree on which day a sale was. */
    static final ZoneId TORONTO = ZoneId.of("America/Toronto");
    private static final int DAYS_IN_WEEK = 7;

    private final WeeklyEarningsDataAccessInterface dataAccess;
    private final WeeklyEarningsOutputBoundary presenter;
    private final Clock clock;

    /**
     * The clock says what "this week" is. The app passes the real clock; tests pass a fixed
     * one so the week is always the same.
     */
    public WeeklyEarningsInteractor(WeeklyEarningsDataAccessInterface dataAccess,
                                    WeeklyEarningsOutputBoundary presenter, Clock clock) {
        this.dataAccess = dataAccess;
        this.presenter = presenter;
        this.clock = clock;
    }

    @Override
    public void execute(WeeklyEarningsInputData inputData) {
        int weeksAgo = inputData.getWeeksAgo();
        if (weeksAgo < 0) {
            // The current UI never sends this: the dropdown only offers this week and earlier ones.
            presenter.prepareFailView("Choose a valid week.");
            return;
        }

        // The chosen week runs from Monday 00:00 to the next Monday 00:00, Toronto time.
        LocalDate today = LocalDate.now(clock.withZone(TORONTO));
        LocalDate monday = today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY)).minusWeeks(weeksAgo);
        Instant weekStart = monday.atStartOfDay(TORONTO).toInstant();
        Instant weekEnd = monday.plusWeeks(1).atStartOfDay(TORONTO).toInstant();
        Instant previousWeekStart = monday.minusWeeks(1).atStartOfDay(TORONTO).toInstant();

        List<CompletedSale> sales;
        List<CompletedSale> previousSales;
        try {
            sales = dataAccess.getSalesData(inputData.getTruckId(), weekStart, weekEnd);
            previousSales = dataAccess.getSalesData(inputData.getTruckId(), previousWeekStart, weekStart);
        }
        catch (DataAccessException exception) {
            // The sales could not be loaded (file unreadable, Supabase unreachable, ...).
            presenter.prepareFailView(exception.getMessage());
            return;
        }

        // Add each sale to the day it was completed on: Monday is index 0, Sunday is 6.
        long[] dailyCents = new long[DAYS_IN_WEEK];
        for (CompletedSale sale : sales) {
            int dayIndex = sale.getCompletedAt().atZone(TORONTO).getDayOfWeek().getValue() - 1;
            dailyCents[dayIndex] = Math.addExact(dailyCents[dayIndex], sale.totalCents());
        }

        // A week with no sales is still a valid report: every day is $0.
        List<DailyEarnings> days = new ArrayList<>();
        long totalCents = 0;
        for (int index = 0; index < DAYS_IN_WEEK; index++) {
            days.add(new DailyEarnings(monday.plusDays(index), dailyCents[index]));
            totalCents = Math.addExact(totalCents, dailyCents[index]);
        }

        long previousTotalCents = 0;
        for (CompletedSale sale : previousSales) {
            previousTotalCents = Math.addExact(previousTotalCents, sale.totalCents());
        }

        // With nothing earned last week there is nothing to compare to (and no percent of $0).
        boolean hasPreviousWeek = previousTotalCents > 0;
        long changeCents = 0;
        int changePercent = 0;
        if (hasPreviousWeek) {
            changeCents = totalCents - previousTotalCents;
            changePercent = (int) Math.round(changeCents * 100.0 / previousTotalCents);
        }

        presenter.prepareSuccessView(new WeeklyEarningsOutputData(monday, days, totalCents,
                hasPreviousWeek, changeCents, changePercent));
    }
}
