package use_case.analysis.weekly_earnings;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** The weekly report sent to the presenter: seven days, the total, and the change from last week. */
public final class WeeklyEarningsOutputData {
    private final LocalDate weekStart;
    private final List<DailyEarnings> days;
    private final long totalCents;
    private final boolean hasPreviousWeek;
    private final long changeCents;
    private final int changePercent;

    public WeeklyEarningsOutputData(LocalDate weekStart, List<DailyEarnings> days, long totalCents,
                                    boolean hasPreviousWeek, long changeCents, int changePercent) {
        this.weekStart = weekStart;
        // Keep a read-only copy so the report can't change after it is sent.
        this.days = Collections.unmodifiableList(new ArrayList<>(days));
        this.totalCents = totalCents;
        this.hasPreviousWeek = hasPreviousWeek;
        this.changeCents = changeCents;
        this.changePercent = changePercent;
    }

    /** The Monday the week starts on. */
    public LocalDate getWeekStart() { return weekStart; }
    /** Monday to Sunday, in order. Days with no sales have 0 revenue. */
    public List<DailyEarnings> getDays() { return days; }
    public long getTotalCents() { return totalCents; }
    /** False when the week before earned nothing, so there is nothing to compare to. */
    public boolean hasPreviousWeek() { return hasPreviousWeek; }
    /** This week's total minus last week's (negative if less). Only meaningful with a previous week. */
    public long getChangeCents() { return changeCents; }
    /** The change as a whole percent of last week's total. Only meaningful with a previous week. */
    public int getChangePercent() { return changePercent; }
}
