package interface_adapter.ordering.cancel_order;

import interface_adapter.ordering.order_board.OrderBoardPresenterSupport;
import interface_adapter.ordering.order_board.OrderBoardViewModel;
import use_case.ordering.cancel_order.CancelOrderOutputBoundary;
import use_case.ordering.cancel_order.CancelOrderOutputData;

/** Takes the cancelled order's ticket off the board. */
public final class CancelOrderPresenter extends OrderBoardPresenterSupport implements CancelOrderOutputBoundary {
    public CancelOrderPresenter(OrderBoardViewModel board) {
        super(board);
    }

    @Override
    public void prepareSuccessView(CancelOrderOutputData outputData) {
        showOrder(outputData.getOrder(), "Order #" + outputData.getOrder().getOrderNumber() + " cancelled.");
    }

    @Override
    public void prepareFailView(String message) {
        showBoardError(message);
    }
}
