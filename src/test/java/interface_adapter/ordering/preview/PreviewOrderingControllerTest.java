package interface_adapter.ordering.preview;

import interface_adapter.ordering.order_board.OrderBoardViewModel;
import interface_adapter.ordering.order_board.OrderTicketRow;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Arrays;
import java.util.Collections;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PreviewOrderingControllerTest {
    private static final Instant NOW = Instant.parse("2026-11-29T18:00:00Z");

    @Test
    void placedOrdersMoveThroughTheLanesAndLeaveWhenCompleted() {
        final OrderBoardViewModel board = new OrderBoardViewModel();
        final PreviewOrderingController controller =
                new PreviewOrderingController(board, Clock.fixed(NOW, ZoneOffset.UTC), 515);
        controller.placeOrder(Collections.emptyList());
        assertTrue(board.getState().getTickets().isEmpty());

        controller.placeOrder(Arrays.asList("2 × Burger", "1 × Pop"));
        assertEquals(516, controller.getNextOrderNumber());
        final OrderTicketRow placed = board.getState().getTickets().get(0);
        assertEquals(515, placed.getOrderNumber());
        assertEquals("PLACED", placed.getStatus());
        assertEquals(NOW, placed.getCreatedAt());

        controller.advance(placed.getOrderId());
        assertEquals("IN_PROGRESS", board.getState().getTickets().get(0).getStatus());
        controller.advance(placed.getOrderId());
        assertEquals("Ready", board.getState().getTickets().get(0).getStatusLabel());
        controller.advance(placed.getOrderId());
        assertTrue(board.getState().getTickets().isEmpty());
        assertEquals("Order #515 is completed.", board.getState().getMessage());
    }

    @Test
    void seededOrdersKeepTheirStatusAndTime() {
        final OrderBoardViewModel board = new OrderBoardViewModel();
        final PreviewOrderingController controller =
                new PreviewOrderingController(board, Clock.fixed(NOW, ZoneOffset.UTC), 1);
        controller.seed(509, Arrays.asList("1 × Fries"), "READY", NOW.minusSeconds(900));
        final OrderTicketRow row = board.getState().getTickets().get(0);
        assertEquals("Ready", row.getStatusLabel());
        assertEquals(NOW.minusSeconds(900), row.getCreatedAt());
    }
}
