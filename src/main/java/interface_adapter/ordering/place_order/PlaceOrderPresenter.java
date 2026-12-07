package interface_adapter.ordering.place_order;

import interface_adapter.ordering.new_order.NewOrderState;
import interface_adapter.ordering.new_order.NewOrderViewModel;
import interface_adapter.ordering.order_board.OrderBoardPresenterSupport;
import interface_adapter.ordering.order_board.OrderBoardViewModel;
import java.util.Objects;
import use_case.ordering.place_order.PlaceOrderOutputBoundary;
import use_case.ordering.place_order.PlaceOrderOutputData;

/** Adds the new ticket to the board and tells the new-order screen to clear its cart. */
public final class PlaceOrderPresenter extends OrderBoardPresenterSupport implements PlaceOrderOutputBoundary {
    private final NewOrderViewModel newOrderViewModel;

    public PlaceOrderPresenter(OrderBoardViewModel board, NewOrderViewModel newOrderViewModel) {
        super(board);
        this.newOrderViewModel = Objects.requireNonNull(newOrderViewModel);
    }

    @Override
    public void prepareSuccessView(PlaceOrderOutputData outputData) {
        final int number = outputData.getOrder().getOrderNumber();
        final String message = "Order #" + number + " placed.";
        showOrder(outputData.getOrder(), message);
        final NewOrderState state = newOrderViewModel.getState();
        state.placed(number, message);
        newOrderViewModel.notifyStateChanged();
    }

    @Override
    public void prepareFailView(String message) {
        final NewOrderState state = newOrderViewModel.getState();
        state.fail(message);
        newOrderViewModel.notifyStateChanged();
    }
}
