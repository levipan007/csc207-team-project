package interface_adapter.ordering.order_board;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import use_case.ordering.order.OrderData;
import use_case.ordering.order.OrderLineData;

/**
 * Turns order snapshots into tickets on the shared order board. Every ordering
 * presenter uses it, so tickets look the same whichever use case changed them.
 */
public class OrderBoardPresenterSupport {
    private final OrderBoardViewModel board;

    public OrderBoardPresenterSupport(OrderBoardViewModel board) {
        this.board = Objects.requireNonNull(board, "board");
    }

    /** Adds the order's ticket, or replaces it; finished and cancelled orders leave the board. */
    protected void showOrder(OrderData order, String message) {
        final List<OrderTicketRow> tickets = new ArrayList<>();
        boolean replaced = false;
        for (OrderTicketRow row : board.getState().getTickets()) {
            if (row.getOrderId().equals(order.getId())) {
                replaced = true;
                if (isOpen(order.getStatus())) {
                    tickets.add(toTicket(order).withPriority(row.getPriorityRank(), row.getPriorityReason()));
                }
            }
            else {
                tickets.add(row);
            }
        }
        if (!replaced && isOpen(order.getStatus())) {
            tickets.add(toTicket(order));
        }
        publish(tickets, message, false);
    }

    /** Replaces every ticket, e.g. when the board is first loaded. */
    protected void showOrders(List<OrderData> orders, String message) {
        final List<OrderTicketRow> tickets = new ArrayList<>();
        for (OrderData order : orders) {
            if (isOpen(order.getStatus())) {
                tickets.add(toTicket(order));
            }
        }
        publish(tickets, message, false);
    }

    /** Keeps the tickets and shows an error. */
    protected void showBoardError(String message) {
        publish(board.getState().getTickets(), message, true);
    }

    /** "2 × Burger (No onions)", the line format the tickets display. */
    public static String itemLine(OrderLineData line) {
        final String text = line.getQuantity() + " × " + line.getName();
        return line.getNote().isEmpty() ? text : text + " (" + line.getNote() + ")";
    }

    /** "Placed", "In progress", "Ready", "Completed" or "Cancelled". */
    public static String statusLabel(String status) {
        final String words = status.toLowerCase().replace('_', ' ');
        return Character.toUpperCase(words.charAt(0)) + words.substring(1);
    }

    private static OrderTicketRow toTicket(OrderData order) {
        final List<String> text = new ArrayList<>();
        final List<TicketLine> lines = new ArrayList<>();
        for (OrderLineData line : order.getLines()) {
            text.add(itemLine(line));
            lines.add(new TicketLine(line.getMenuItemId(), line.getName(), line.getUnitPriceCents(),
                    line.getQuantity(), line.getNote()));
        }
        return new OrderTicketRow(order.getId(), order.getOrderNumber(), text, statusLabel(order.getStatus()),
                order.getStatus(), order.getCreatedAt()).withLines(lines);
    }

    private static boolean isOpen(String status) {
        return "PLACED".equals(status) || "IN_PROGRESS".equals(status) || "READY".equals(status);
    }

    private void publish(List<OrderTicketRow> tickets, String message, boolean error) {
        final OrderBoardState state = new OrderBoardState();
        state.setTickets(tickets);
        if (error) {
            state.fail(message);
        }
        else {
            state.succeed(message);
        }
        board.setState(state);
        board.notifyStateChanged();
    }
}
