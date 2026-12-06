package interface_adapter.ordering;

import entity.Order;
import entity.OrderItem;
import interface_adapter.ordering.cancel_order.CancelOrderController;
import interface_adapter.ordering.cancel_order.CancelOrderPresenter;
import interface_adapter.ordering.edit_order.EditOrderController;
import interface_adapter.ordering.edit_order.EditOrderPresenter;
import interface_adapter.ordering.new_order.NewOrderViewModel;
import interface_adapter.ordering.order_board.OrderBoardViewModel;
import interface_adapter.ordering.place_order.PlaceOrderPresenter;
import interface_adapter.session.CurrentSession;
import org.junit.jupiter.api.Test;
import use_case.ordering.cancel_order.CancelOrderInputData;
import use_case.ordering.cancel_order.CancelOrderOutputData;
import use_case.ordering.edit_order.EditOrderInputData;
import use_case.ordering.edit_order.EditOrderOutputData;
import use_case.ordering.order.OrderData;
import use_case.ordering.place_order.PlaceOrderOutputData;
import java.time.Instant;
import java.util.List;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class EditCancelAdaptersTest {
    private final OrderBoardViewModel board = new OrderBoardViewModel();
    private final NewOrderViewModel newOrder = new NewOrderViewModel();
    private final Order order = new Order("o1", "truck-1", 7, List.of(new OrderItem("pop", "Pop", 250, 1, "")),
            Instant.parse("2026-12-06T18:00:00Z"));

    @Test
    void controllersSendTheSessionTruck() {
        final CurrentSession session = new CurrentSession();
        session.logIn("owner", "truck-3");
        final EditOrderInputData[] edit = new EditOrderInputData[1];
        final CancelOrderInputData[] cancel = new CancelOrderInputData[1];

        new EditOrderController(input -> edit[0] = input, session)
                .execute("o1", List.of(new OrderLineInput("pop", 3, "")));
        new CancelOrderController(input -> cancel[0] = input, session).execute("o1");

        assertEquals("truck-3", edit[0].getTruckId());
        assertEquals("o1", edit[0].getOrderId());
        assertEquals(3, edit[0].getLines().get(0).getQuantity());
        assertEquals("truck-3", cancel[0].getTruckId());
        assertEquals("o1", cancel[0].getOrderId());
    }

    @Test
    void editReplacesTheTicketInPlace() {
        new PlaceOrderPresenter(board, newOrder).prepareSuccessView(new PlaceOrderOutputData(new OrderData(order)));
        order.replaceItems(List.of(new OrderItem("pop", "Pop", 250, 4, "Ice")));

        new EditOrderPresenter(board, newOrder).prepareSuccessView(new EditOrderOutputData(new OrderData(order)));

        assertEquals(1, board.getState().getTickets().size());
        assertEquals(List.of("4 × Pop (Ice)"), board.getState().getTickets().get(0).getItemLines());
        assertEquals("Order #7 updated.", newOrder.getState().getMessage());
        assertEquals(2, newOrder.getState().getPlacedCount());
    }

    @Test
    void cancelTakesTheTicketOffAndFailureKeepsIt() {
        new PlaceOrderPresenter(board, newOrder).prepareSuccessView(new PlaceOrderOutputData(new OrderData(order)));
        final CancelOrderPresenter presenter = new CancelOrderPresenter(board);

        presenter.prepareFailView("Order #7 is ready, so it can't be cancelled.");
        assertEquals(1, board.getState().getTickets().size());
        assertTrue(board.getState().isError());

        order.cancel();
        presenter.prepareSuccessView(new CancelOrderOutputData(new OrderData(order)));
        assertTrue(board.getState().getTickets().isEmpty());
        assertEquals("Order #7 cancelled.", board.getState().getMessage());
    }
}
