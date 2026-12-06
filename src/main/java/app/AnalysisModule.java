package app;

import data_access.analysis.rank_item.RankItemDataAccessObject;
import interface_adapter.analysis.rank_item.RankItemController;
import interface_adapter.analysis.rank_item.RankItemPresenter;
import interface_adapter.analysis.rank_item.RankItemViewModel;
import java.util.Objects;
import javax.swing.JTabbedPane;
import use_case.analysis.rank_item.RankItemInteractor;
import view.analysis.rank_item.AnalyticsView;

/**
 * Wires analytics and order-priority recommendations (Heng). Adds the
 * "Analysis" tab. Gets the order board from {@link OrderingModule}.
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
        final RankItemViewModel viewModel = new RankItemViewModel();
        final RankItemPresenter presenter = new RankItemPresenter(viewModel);
        final RankItemInteractor interactor = new RankItemInteractor(new RankItemDataAccessObject(context.getSalesDataAccess()), presenter);
        final RankItemController controller = new RankItemController(interactor, context.getSession());
        final AnalyticsView analytics = new AnalyticsView(viewModel, controller);
        tabs.addTab("Analysis", analytics);
        // Rank as soon as the user opens the Analysis tab, with whatever the dropdowns
        // show (Units sold by default), so the table is never empty on arrival.
        tabs.addChangeListener(event -> {
            if (tabs.getSelectedComponent() == analytics) {
                analytics.refresh();
            }
        });
    }
}
