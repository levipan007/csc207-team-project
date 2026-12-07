package app;

import data_access.analysis.rank_item.RankItemDataAccessObject;
import interface_adapter.analysis.rank_item.RankItemController;
import interface_adapter.analysis.rank_item.RankItemPresenter;
import interface_adapter.analysis.rank_item.RankItemViewModel;
import interface_adapter.analysis.weekly_earnings.WeeklyEarningsController;
import interface_adapter.analysis.weekly_earnings.WeeklyEarningsPresenter;
import interface_adapter.analysis.weekly_earnings.WeeklyEarningsViewModel;
import java.time.Clock;
import java.util.Objects;
import javax.swing.JPanel;
import javax.swing.JTabbedPane;
import use_case.analysis.rank_item.RankItemInteractor;
import use_case.analysis.weekly_earnings.WeeklyEarningsInteractor;
import view.analysis.rank_item.AnalyticsView;
import view.analysis.weekly_earnings.WeeklyEarningsView;
import view.theme.Tabs;

/**
 * Wires analytics and order-priority recommendations (Heng). Adds the
 * "Analysis" tab, which holds one sub-tab per analysis use case. Gets the
 * order board from {@link OrderingModule}.
 */
public final class AnalysisModule implements AppModule {
    private final AppContext context;
    private final OrderingModule ordering;

    public AnalysisModule(AppContext context, OrderingModule ordering) {
        this.context = Objects.requireNonNull(context);
        this.ordering = Objects.requireNonNull(ordering);
    }

    @Override
    public void addTabs(JTabbedPane tabs) {
        final AnalyticsView analytics = buildRankItems();
        final WeeklyEarningsView weekly = buildWeeklyEarnings();

        final JTabbedPane analysisTabs = new JTabbedPane();
        analysisTabs.addTab("Rank items", analytics);
        analysisTabs.addTab("Weekly earnings", weekly);
        // The two screens switch with chips instead of a second row of native tabs.
        final JPanel analysis = Tabs.chips(analysisTabs);
        tabs.addTab("Analysis", analysis);

        // Load whichever sub-tab is showing as soon as the user opens the Analysis tab,
        // or switches sub-tab, so a screen is never empty on arrival.
        final Runnable refreshShown = () -> {
            if (analysisTabs.getSelectedComponent() == analytics) {
                analytics.refresh();
            }
            else {
                weekly.refresh();
            }
        };
        tabs.addChangeListener(event -> {
            if (tabs.getSelectedComponent() == analysis) {
                refreshShown.run();
            }
        });
        analysisTabs.addChangeListener(event -> refreshShown.run());
    }

    private AnalyticsView buildRankItems() {
        final RankItemViewModel viewModel = new RankItemViewModel();
        final RankItemPresenter presenter = new RankItemPresenter(viewModel);
        final RankItemInteractor interactor = new RankItemInteractor(
                new RankItemDataAccessObject(context.getSalesDataAccess()), presenter);
        final RankItemController controller = new RankItemController(interactor, context.getSession());
        return new AnalyticsView(viewModel, controller);
    }

    private WeeklyEarningsView buildWeeklyEarnings() {
        final WeeklyEarningsViewModel viewModel = new WeeklyEarningsViewModel();
        final WeeklyEarningsPresenter presenter = new WeeklyEarningsPresenter(viewModel);
        final WeeklyEarningsInteractor interactor = new WeeklyEarningsInteractor(
                context.getSalesDataAccess(), presenter, Clock.systemDefaultZone());
        final WeeklyEarningsController controller = new WeeklyEarningsController(interactor, context.getSession());
        return new WeeklyEarningsView(viewModel, controller);
    }
}
