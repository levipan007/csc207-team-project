package app;

import data_access.analysis.RankItemDataAccessObject;
import interface_adapter.analysis.RankItemController;
import interface_adapter.analysis.RankItemPresenter;
import interface_adapter.analysis.RankItemViewModel;
import java.util.Objects;
import javax.swing.JTabbedPane;
import use_case.analysis.RankItemInteractor;
import view.analysis.AnalyticsView;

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
        tabs.addTab("Analysis", new AnalyticsView(viewModel, controller));
    }
}
