package interface_adapter.analysis.rank_item;

import interface_adapter.session.CurrentSession;
import use_case.analysis.rank_item.RankItemInputBoundary;
import use_case.analysis.rank_item.RankItemInputData;
import use_case.analysis.rank_item.SortRanking;

/** Passes rank item requests from the view to the use case. */
public final class RankItemController {
    // Sort keys sent by AnalyticsView, one per SortRanking algorithm:
    //   "units"    -> units sold, most first
    //   "revenue"  -> revenue, most first
    //   "least"    -> units sold, fewest first
    //   "trending" -> change from the previous period
    private final RankItemInputBoundary interactor;
    private final CurrentSession session;

    public RankItemController(RankItemInputBoundary interactor, CurrentSession session) {
        this.interactor = interactor;
        this.session = session;
    }

    public void execute(String timePeriod, String sortKey) {
        final SortRanking sorting = SortRankingFactory.fromKey(sortKey);
        interactor.execute(new RankItemInputData(session.getTruckId(), timePeriod, sorting));
    }
}
