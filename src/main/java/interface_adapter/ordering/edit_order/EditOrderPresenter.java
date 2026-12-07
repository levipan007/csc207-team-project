package interface_adapter.ordering.edit_order;

import interface_adapter.ordering.new_order.NewOrderState;
import interface_adapter.ordering.new_order.NewOrderViewModel;
import interface_adapter.ordering.order_board.OrderBoardPresenterSupport;
import interface_adapter.ordering.order_board.OrderBoardViewModel;
import java.util.Objects;
import use_case.ordering.edit_order.EditOrderOutputBoundary;
import use_case.ordering.edit_order.EditOrderOutputData;

/** Updates the order's ticket and takes the order screen out of edit mode. */
public final class EditOrderPresenter extends OrderBoardPresenterSupport implements EditOrderOutputBoundary {
    private final NewOrderViewModel newOrderViewModel;

    public EditOrderPresenter(OrderBoardViewModel board, NewOrderViewModel newOrderViewModel) {
        super(board);
        this.newOrderViewModel = Objects.requireNonNull(newOrderViewModel);
    }

    @Override
    public void prepareSuccessView(EditOrderOutputData outputData) {
        final int number = outputData.getOrder().getOrderNumber();
        final String message = "Order #" + number + " updated.";
        showOrder(outputData.getOrder(), message);
        final NewOrderState state = newOrderViewModel.getState();
        state.edited(number, message);
        newOrderViewModel.notifyStateChanged();
    }

    @Override
    public void prepareFailView(String message) {
        final NewOrderState state = newOrderViewModel.getState();
        state.fail(message);
        newOrderViewModel.notifyStateChanged();
    }
}
