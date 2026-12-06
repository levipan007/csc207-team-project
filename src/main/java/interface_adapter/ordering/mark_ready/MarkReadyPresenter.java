package interface_adapter.ordering.mark_ready;

import interface_adapter.ordering.order_board.OrderBoardPresenterSupport;
import interface_adapter.ordering.order_board.OrderBoardViewModel;
import use_case.ordering.mark_ready.MarkReadyOutputBoundary;
import use_case.ordering.mark_ready.MarkReadyOutputData;

/** Moves the ticket to the Ready lane. */
public final class MarkReadyPresenter extends OrderBoardPresenterSupport implements MarkReadyOutputBoundary {
    public MarkReadyPresenter(OrderBoardViewModel board) {
        super(board);
    }

    @Override
    public void prepareSuccessView(MarkReadyOutputData outputData) {
        showOrder(outputData.getOrder(), "Order #" + outputData.getOrder().getOrderNumber() + " is ready for pickup.");
    }

    @Override
    public void prepareFailView(String message) {
        showBoardError(message);
    }
}
