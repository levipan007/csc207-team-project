package interface_adapter.ordering.view_order_menu;

import interface_adapter.ordering.new_order.MenuOption;
import interface_adapter.ordering.new_order.NewOrderState;
import interface_adapter.ordering.new_order.NewOrderViewModel;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import use_case.ordering.view_order_menu.OrderMenuItemData;
import use_case.ordering.view_order_menu.ViewOrderMenuOutputBoundary;
import use_case.ordering.view_order_menu.ViewOrderMenuOutputData;

/** Turns the menu into tiles for the new-order screen. */
public final class ViewOrderMenuPresenter implements ViewOrderMenuOutputBoundary {
    private final NewOrderViewModel viewModel;

    public ViewOrderMenuPresenter(NewOrderViewModel viewModel) {
        this.viewModel = Objects.requireNonNull(viewModel);
    }

    @Override
    public void prepareSuccessView(ViewOrderMenuOutputData outputData) {
        final List<MenuOption> options = new ArrayList<>();
        for (OrderMenuItemData item : outputData.getItems()) {
            options.add(new MenuOption(item.getId(), item.getName(), item.getPriceCents(), item.getCategory(),
                    item.isAvailable(), item.getImageReference(), item.getPrepTimeMinutes()));
        }
        final NewOrderState state = viewModel.getState();
        state.setOptions(options);
        viewModel.notifyStateChanged();
    }

    @Override
    public void prepareFailView(String message) {
        final NewOrderState state = viewModel.getState();
        state.fail(message);
        viewModel.notifyStateChanged();
    }
}
