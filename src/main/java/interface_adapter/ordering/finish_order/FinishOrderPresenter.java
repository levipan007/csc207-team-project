package interface_adapter.ordering.finish_order;

import interface_adapter.ordering.order_board.OrderBoardPresenterSupport;
import interface_adapter.ordering.order_board.OrderBoardViewModel;
import use_case.ordering.finish_order.FinishOrderOutputBoundary;
import use_case.ordering.finish_order.FinishOrderOutputData;

/** Takes the finished order's ticket off the board. */
public final class FinishOrderPresenter extends OrderBoardPresenterSupport implements FinishOrderOutputBoundary {
    public FinishOrderPresenter(OrderBoardViewModel board) {
        super(board);
    }

    @Override
    public void prepareSuccessView(FinishOrderOutputData outputData) {
        showOrder(outputData.getOrder(), "Order #" + outputData.getOrder().getOrderNumber() + " handed over.");
    }

    @Override
    public void prepareFailView(String message) {
        showBoardError(message);
    }
}
