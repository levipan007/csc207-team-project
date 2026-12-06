package use_case.ordering.view_order_menu;

import entity.MenuItem;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import use_case.shared.DataAccessException;

/**
 * Loads the items the owner can order from: everything not archived, sold-out
 * items included so the screen can show them greyed out.
 */
public final class ViewOrderMenuInteractor implements ViewOrderMenuInputBoundary {
    private final ViewOrderMenuDataAccessInterface menu;
    private final ViewOrderMenuOutputBoundary presenter;

    public ViewOrderMenuInteractor(ViewOrderMenuDataAccessInterface menu, ViewOrderMenuOutputBoundary presenter) {
        this.menu = Objects.requireNonNull(menu, "menu");
        this.presenter = Objects.requireNonNull(presenter, "presenter");
    }

    @Override
    public void execute(ViewOrderMenuInputData inputData) {
        if (inputData == null || inputData.getTruckId() == null || inputData.getTruckId().trim().isEmpty()) {
            presenter.prepareFailView("Log in to take orders.");
            return;
        }
        final String truckId = inputData.getTruckId().trim();
        final List<OrderMenuItemData> items = new ArrayList<>();
        try {
            for (MenuItem item : menu.getAllForTruck(truckId)) {
                if (!item.isArchived() && truckId.equals(item.getTruckId())) {
                    items.add(new OrderMenuItemData(item));
                }
            }
        }
        catch (DataAccessException exception) {
            presenter.prepareFailView("Could not load the menu. Please try again.");
            return;
        }
        presenter.prepareSuccessView(new ViewOrderMenuOutputData(items));
    }
}
