package interface_adapter.analysis.weekly_earnings;

/** One display-ready line of the weekly report: a day and what it earned, already formatted. */
public final class WeeklyEarningsRow {
    private final String day;
    private final String revenue;

    public WeeklyEarningsRow(String day, String revenue) {
        this.day = day;
        this.revenue = revenue;
    }

    public String getDay() { return day; }
    public String getRevenue() { return revenue; }
}
