package interface_adapter.ordering.view_open_orders;

import interface_adapter.ordering.new_order.NewOrderState;
import interface_adapter.ordering.new_order.NewOrderViewModel;
import interface_adapter.ordering.order_board.OrderBoardPresenterSupport;
import interface_adapter.ordering.order_board.OrderBoardViewModel;
import java.util.Objects;
import use_case.ordering.view_open_orders.ViewOpenOrdersOutputBoundary;
import use_case.ordering.view_open_orders.ViewOpenOrdersOutputData;

/** Fills the board with the open orders and tells the order screen the next order number. */
public final class ViewOpenOrdersPresenter extends OrderBoardPresenterSupport
        implements ViewOpenOrdersOutputBoundary {
    private final NewOrderViewModel newOrderViewModel;

    public ViewOpenOrdersPresenter(OrderBoardViewModel board, NewOrderViewModel newOrderViewModel) {
        super(board);
        this.newOrderViewModel = Objects.requireNonNull(newOrderViewModel);
    }

    @Override
    public void prepareSuccessView(ViewOpenOrdersOutputData outputData) {
        showOrders(outputData.getOrders(), "");
        final NewOrderState state = newOrderViewModel.getState();
        state.setNextOrderNumber(outputData.getNextOrderNumber());
        newOrderViewModel.notifyStateChanged();
    }

    @Override
    public void prepareFailView(String message) {
        showBoardError(message);
    }
}
