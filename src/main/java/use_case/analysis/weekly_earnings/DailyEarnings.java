package use_case.analysis.weekly_earnings;

import java.time.LocalDate;

/** Revenue earned on one day of the week (not yet formatted). */
public final class DailyEarnings {
    private final LocalDate date;
    private final long revenueCents;

    public DailyEarnings(LocalDate date, long revenueCents) {
        this.date = date;
        this.revenueCents = revenueCents;
    }

    public LocalDate getDate() { return date; }
    public long getRevenueCents() { return revenueCents; }
}
