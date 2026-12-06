package interface_adapter.analysis.rank_item;

import java.util.ArrayList;
import java.util.List;
import use_case.analysis.rank_item.ItemSalesTotal;
import use_case.analysis.rank_item.RankItemOutputBoundary;
import use_case.analysis.rank_item.RankItemOutputData;

/** Presents rank item results. */
public final class RankItemPresenter implements RankItemOutputBoundary {
    private final RankItemViewModel viewModel;

    public RankItemPresenter(RankItemViewModel viewModel) {
        this.viewModel = viewModel;
    }

    @Override
    public void prepareSuccessView(RankItemOutputData outputData) {
        // Turn each item total into a display-ready row. The list is already in ranked
        // order, so the rank is just its position: 1, 2, 3...
        final List<RankItemRow> rows = new ArrayList<>();
        int rank = 1;
        for (ItemSalesTotal item : outputData.getItems()) {
            rows.add(new RankItemRow(rank, item.getName(),
                    String.valueOf(item.getUnitsSold()),
                    formatDollars(item.getRevenueCents())));
            rank++;
        }
        
        final RankItemState state = viewModel.getState();
        state.setRows(rows);
        if (outputData.isMissingPreviousPeriod()) {
            state.succeed("There is no previous data to compare to.");
        }
        else if (rows.isEmpty()) {
            state.succeed("No sales in this period.");
        }
        else {
            state.succeed("");
        }
        viewModel.notifyStateChanged();
    }

    /** Turns cents into dollars for the screen, e.g. 2850 becomes "$28.50". */
    private static String formatDollars(long cents) {
        return String.format("$%d.%02d", cents / 100, cents % 100);
    }

    @Override
    public void prepareFailView(String errorMessage) {
        // Store the error (the old rows stay), then tell the view to redraw, not applicable for the implementation rn. 
        final RankItemState state = viewModel.getState();
        state.fail(errorMessage);
        viewModel.notifyStateChanged();
    }
}
