package interface_adapter.ordering.preview;

import interface_adapter.ordering.order_board.OrderBoardState;
import interface_adapter.ordering.order_board.OrderBoardViewModel;
import interface_adapter.ordering.order_board.OrderTicketRow;
import java.time.Clock;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * A stand-in for the place-order, start-cooking, mark-ready and complete use
 * cases, so the redesigned screens can be tried before those exist. It edits the
 * shared order board directly and keeps nothing on disk.
 *
 * <p>TODO(ordering): replace each method with a controller that calls its interactor.
 */
public final class PreviewOrderingController {
    private final OrderBoardViewModel board;
    private final Clock clock;
    private int nextOrderNumber;

    public PreviewOrderingController(OrderBoardViewModel board, Clock clock, int firstOrderNumber) {
        this.board = Objects.requireNonNull(board);
        this.clock = Objects.requireNonNull(clock);
        this.nextOrderNumber = firstOrderNumber;
    }

    /** The number the next placed order will get, shown in the order panel's title. */
    public int getNextOrderNumber() {
        return nextOrderNumber;
    }

    /** Adds an order to the board's New column. */
    public void placeOrder(List<String> itemLines) {
        if (itemLines.isEmpty()) {
            return;
        }
        final int number = nextOrderNumber++;
        final List<OrderTicketRow> tickets = new ArrayList<>(board.getState().getTickets());
        tickets.add(new OrderTicketRow("preview-" + number, number, itemLines, "Placed", "PLACED",
                clock.instant()));
        publish(tickets, "Order #" + number + " placed.");
    }

    /** Adds an order that was placed earlier, e.g. sample tickets for the preview. */
    public void seed(int number, List<String> itemLines, String status, Instant placedAt) {
        final List<OrderTicketRow> tickets = new ArrayList<>(board.getState().getTickets());
        tickets.add(new OrderTicketRow("preview-" + number, number, itemLines, label(status), status, placedAt));
        publish(tickets, "");
    }

    /** Moves an order one step: placed, in progress, ready, then off the board once completed. */
    public void advance(String orderId) {
        final List<OrderTicketRow> tickets = new ArrayList<>();
        String message = "";
        for (OrderTicketRow row : board.getState().getTickets()) {
            if (!row.getOrderId().equals(orderId)) {
                tickets.add(row);
                continue;
            }
            final String next = next(row.getStatus());
            message = "Order #" + row.getOrderNumber() + " is " + label(next).toLowerCase() + ".";
            if (!"COMPLETED".equals(next)) {
                tickets.add(new OrderTicketRow(row.getOrderId(), row.getOrderNumber(), row.getItemLines(),
                        label(next), next, row.getCreatedAt()));
            }
        }
        publish(tickets, message);
    }

    private void publish(List<OrderTicketRow> tickets, String message) {
        final OrderBoardState state = new OrderBoardState();
        state.setTickets(tickets);
        state.succeed(message);
        board.setState(state);
        board.notifyStateChanged();
    }

    private static String next(String status) {
        switch (status) {
            case "PLACED":
                return "IN_PROGRESS";
            case "IN_PROGRESS":
                return "READY";
            default:
                return "COMPLETED";
        }
    }

    private static String label(String status) {
        switch (status) {
            case "PLACED":
                return "Placed";
            case "IN_PROGRESS":
                return "In progress";
            case "READY":
                return "Ready";
            default:
                return "Completed";
        }
    }
}
