package use_case.analysis.rank_item;

/** The truck, time period and sorting requested for a ranking. */
public final class RankItemInputData {
    private final String truckId;
    private final String timePeriod;
    private final SortRanking sorting;

    public RankItemInputData(String truckId, String timePeriod, SortRanking sorting) {
        this.truckId = truckId;
        this.timePeriod = timePeriod;
        this.sorting = sorting;
    }

    public String getTruckId() { return truckId; }
    public String getTimePeriod() { return timePeriod; }
    public SortRanking getSorting() { return sorting; }
}
