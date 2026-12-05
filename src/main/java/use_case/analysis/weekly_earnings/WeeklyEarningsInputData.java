package use_case.analysis.weekly_earnings;

/** The truck and the week requested: 0 is this week, 1 is last week, and so on. */
public final class WeeklyEarningsInputData {
    private final String truckId;
    private final int weeksAgo;

    public WeeklyEarningsInputData(String truckId, int weeksAgo) {
        this.truckId = truckId;
        this.weeksAgo = weeksAgo;
    }

    public String getTruckId() { return truckId; }
    public int getWeeksAgo() { return weeksAgo; }
}
