package interface_adapter.analysis;

import use_case.analysis.RankItemOutputBoundary;
import use_case.analysis.RankItemOutputData;

/** Presents rank item results. */
public final class RankItemPresenter implements RankItemOutputBoundary {
    private final RankItemViewModel viewModel;

    public RankItemPresenter(RankItemViewModel viewModel) {
        this.viewModel = viewModel;
    }

    @Override
    public void prepareSuccessView(RankItemOutputData outputData) {
        // TODO: turn each item into a RankItemRow ("$28.50", rank 1, 2, 3...),
        // put the rows in the view model's state, then notify the view.
    }

    @Override
    public void prepareFailView(String errorMessage) {
        // Store the error (the old rows stay), then tell the view to redraw.
        final RankItemState state = viewModel.getState();
        state.fail(errorMessage);
        viewModel.notifyStateChanged();
    }
}
