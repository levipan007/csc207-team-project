package interface_adapter.ordering;

import entity.Order;
import entity.OrderItem;
import interface_adapter.ordering.finish_order.FinishOrderController;
import interface_adapter.ordering.finish_order.FinishOrderPresenter;
import interface_adapter.ordering.mark_ready.MarkReadyController;
import interface_adapter.ordering.mark_ready.MarkReadyPresenter;
import interface_adapter.ordering.order_board.OrderBoardViewModel;
import interface_adapter.ordering.order_board.OrderTicketRow;
import interface_adapter.ordering.start_cooking.StartCookingController;
import interface_adapter.ordering.start_cooking.StartCookingPresenter;
import interface_adapter.session.CurrentSession;
import org.junit.jupiter.api.Test;
import use_case.ordering.finish_order.FinishOrderInputData;
import use_case.ordering.finish_order.FinishOrderOutputData;
import use_case.ordering.mark_ready.MarkReadyInputData;
import use_case.ordering.mark_ready.MarkReadyOutputData;
import use_case.ordering.order.OrderData;
import use_case.ordering.start_cooking.StartCookingInputData;
import use_case.ordering.start_cooking.StartCookingOutputData;
import java.time.Instant;
import java.util.List;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class LifecycleAdaptersTest {
    private static final Instant PLACED = Instant.parse("2026-12-06T18:00:00Z");

    @Test
    void controllersSendTheSessionTruckAndOrder() {
        final CurrentSession session = new CurrentSession();
        session.logIn("owner", "truck-4");
        final Object[] received = new Object[3];
        new StartCookingController(input -> received[0] = input, session).execute("o1");
        new MarkReadyController(input -> received[1] = input, session).execute("o2");
        new FinishOrderController(input -> received[2] = input, session).execute("o3");
        assertEquals("truck-4", ((StartCookingInputData) received[0]).getTruckId());
        assertEquals("o1", ((StartCookingInputData) received[0]).getOrderId());
        assertEquals("o2", ((MarkReadyInputData) received[1]).getOrderId());
        assertEquals("o3", ((FinishOrderInputData) received[2]).getOrderId());
    }

    @Test
    void ticketMovesThroughTheLanesAndLeavesWhenFinished() {
        final OrderBoardViewModel board = new OrderBoardViewModel();
        final Order order = new Order("o1", "truck-1", 9, List.of(new OrderItem("pop", "Pop", 250, 1, "")), PLACED);

        order.startCooking();
        new StartCookingPresenter(board).prepareSuccessView(new StartCookingOutputData(new OrderData(order)));
        assertTicket(board, "IN_PROGRESS", "In progress");
        assertEquals("Order #9 is cooking.", board.getState().getMessage());

        order.markReady(PLACED.plusSeconds(60));
        new MarkReadyPresenter(board).prepareSuccessView(new MarkReadyOutputData(new OrderData(order)));
        assertTicket(board, "READY", "Ready");
        assertEquals("Order #9 is ready for pickup.", board.getState().getMessage());

        order.complete(PLACED.plusSeconds(120));
        new FinishOrderPresenter(board).prepareSuccessView(new FinishOrderOutputData(new OrderData(order)));
        assertTrue(board.getState().getTickets().isEmpty());
        assertEquals("Order #9 handed over.", board.getState().getMessage());
    }

    @Test
    void failuresShowAnErrorAndKeepTheTickets() {
        final OrderBoardViewModel board = new OrderBoardViewModel();
        final Order order = new Order("o1", "truck-1", 9, List.of(new OrderItem("pop", "Pop", 250, 1, "")), PLACED);
        order.startCooking();
        new StartCookingPresenter(board).prepareSuccessView(new StartCookingOutputData(new OrderData(order)));

        new MarkReadyPresenter(board).prepareFailView("Could not save the order. Please try again.");

        assertTrue(board.getState().isError());
        assertEquals(1, board.getState().getTickets().size());
    }

    private static void assertTicket(OrderBoardViewModel board, String status, String label) {
        assertEquals(1, board.getState().getTickets().size());
        final OrderTicketRow ticket = board.getState().getTickets().get(0);
        assertEquals(status, ticket.getStatus());
        assertEquals(label, ticket.getStatusLabel());
    }
}
