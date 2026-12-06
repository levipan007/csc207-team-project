package interface_adapter.ordering.start_cooking;

import interface_adapter.ordering.order_board.OrderBoardPresenterSupport;
import interface_adapter.ordering.order_board.OrderBoardViewModel;
import use_case.ordering.start_cooking.StartCookingOutputBoundary;
import use_case.ordering.start_cooking.StartCookingOutputData;

/** Moves the ticket to the In progress lane. */
public final class StartCookingPresenter extends OrderBoardPresenterSupport implements StartCookingOutputBoundary {
    public StartCookingPresenter(OrderBoardViewModel board) {
        super(board);
    }

    @Override
    public void prepareSuccessView(StartCookingOutputData outputData) {
        showOrder(outputData.getOrder(), "Order #" + outputData.getOrder().getOrderNumber() + " is cooking.");
    }

    @Override
    public void prepareFailView(String message) {
        showBoardError(message);
    }
}
