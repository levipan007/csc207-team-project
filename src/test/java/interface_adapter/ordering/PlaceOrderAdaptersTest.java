package interface_adapter.ordering;

import entity.Order;
import entity.OrderItem;
import interface_adapter.ordering.new_order.NewOrderViewModel;
import interface_adapter.ordering.order_board.OrderBoardViewModel;
import interface_adapter.ordering.order_board.OrderTicketRow;
import interface_adapter.ordering.place_order.PlaceOrderController;
import interface_adapter.ordering.place_order.PlaceOrderPresenter;
import interface_adapter.session.CurrentSession;
import org.junit.jupiter.api.Test;
import use_case.ordering.order.OrderData;
import use_case.ordering.place_order.PlaceOrderInputData;
import use_case.ordering.place_order.PlaceOrderOutputData;
import java.time.Instant;
import java.util.List;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PlaceOrderAdaptersTest {
    @Test
    void controllerSendsTheSessionTruckAndTheCart() {
        final PlaceOrderInputData[] received = new PlaceOrderInputData[1];
        final CurrentSession session = new CurrentSession();
        session.logIn("owner-1", "truck-9");

        new PlaceOrderController(input -> received[0] = input, session)
                .execute(List.of(new OrderLineInput("burger", 2, "No onions")));

        assertEquals("truck-9", received[0].getTruckId());
        assertEquals("burger", received[0].getLines().get(0).getMenuItemId());
        assertEquals(2, received[0].getLines().get(0).getQuantity());
        assertEquals("No onions", received[0].getLines().get(0).getNote());
    }

    @Test
    void successAddsATicketAndClearsTheCart() {
        final OrderBoardViewModel board = new OrderBoardViewModel();
        final NewOrderViewModel newOrder = new NewOrderViewModel();
        final int[] notified = new int[2];
        board.addListener(() -> notified[0]++);
        newOrder.addListener(() -> notified[1]++);
        final Order order = new Order("o1", "truck-1", 12, List.of(
                new OrderItem("burger", "Burger", 1250, 2, "No onions"),
                new OrderItem("pop", "Pop", 250, 1, "")), Instant.parse("2026-12-06T18:00:00Z"));

        new PlaceOrderPresenter(board, newOrder).prepareSuccessView(new PlaceOrderOutputData(new OrderData(order)));

        final OrderTicketRow ticket = board.getState().getTickets().get(0);
        assertEquals(12, ticket.getOrderNumber());
        assertEquals(List.of("2 × Burger (No onions)", "1 × Pop"), ticket.getItemLines());
        assertEquals("Placed", ticket.getStatusLabel());
        assertEquals("PLACED", ticket.getStatus());
        assertEquals(1, newOrder.getState().getPlacedCount());
        assertEquals(12, newOrder.getState().getLastOrderNumber());
        assertEquals("Order #12 placed.", newOrder.getState().getMessage());
        assertFalse(newOrder.getState().isError());
        assertEquals(1, notified[0]);
        assertEquals(1, notified[1]);
    }

    @Test
    void failureShowsTheMessageAndLeavesTheBoardAlone() {
        final OrderBoardViewModel board = new OrderBoardViewModel();
        final NewOrderViewModel newOrder = new NewOrderViewModel();

        new PlaceOrderPresenter(board, newOrder).prepareFailView("Sold out: Fries.");

        assertTrue(newOrder.getState().isError());
        assertEquals("Sold out: Fries.", newOrder.getState().getMessage());
        assertEquals(0, newOrder.getState().getPlacedCount());
        assertTrue(board.getState().getTickets().isEmpty());
    }
}
