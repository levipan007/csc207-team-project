package interface_adapter.analysis.order_priority;

import interface_adapter.ordering.order_board.OrderBoardState;
import interface_adapter.ordering.order_board.OrderBoardViewModel;
import interface_adapter.ordering.order_board.OrderTicketRow;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import use_case.analysis.order_priority.OrderPriorityOutputBoundary;
import use_case.analysis.order_priority.OrderPriorityOutputData;
import use_case.analysis.order_priority.PrioritizedOrder;

/**
 * Puts each order's place in the cooking queue on its ticket in the shared order board,
 * e.g. "Cook 1st · Already cooking". Tickets that are not in the queue lose their label.
 */
public final class OrderPriorityPresenter implements OrderPriorityOutputBoundary {
    private final OrderBoardViewModel board;

    public OrderPriorityPresenter(OrderBoardViewModel board) {
        this.board = board;
    }

    @Override
    public void prepareSuccessView(OrderPriorityOutputData outputData) {
        Map<String, PrioritizedOrder> queue = new HashMap<>();
        for (PrioritizedOrder order : outputData.getOrders()) {
            queue.put(order.getOrderId(), order);
        }

        OrderBoardState old = board.getState();
        List<OrderTicketRow> tickets = new ArrayList<>();
        for (OrderTicketRow ticket : old.getTickets()) {
            PrioritizedOrder order = queue.get(ticket.getOrderId());
            if (order == null) {
                // Ready orders, or orders the queue doesn't know about: no label.
                tickets.add(ticket.withPriority(0, ""));
            }
            else {
                tickets.add(ticket.withPriority(order.getRank(), label(order)));
            }
        }

        // Only the labels change: the board keeps its message.
        OrderBoardState state = new OrderBoardState();
        state.setTickets(tickets);
        if (old.isError()) {
            state.fail(old.getMessage());
        }
        else {
            state.succeed(old.getMessage());
        }
        publish(state);
    }

    @Override
    public void prepareFailView(String errorMessage) {
        // Keep the tickets but drop their labels: an old label may no longer be true,
        // e.g. a ticket just marked ready would still say "Already cooking".
        List<OrderTicketRow> tickets = new ArrayList<>();
        for (OrderTicketRow ticket : board.getState().getTickets()) {
            tickets.add(ticket.withPriority(0, ""));
        }
        OrderBoardState state = new OrderBoardState();
        state.setTickets(tickets);
        state.fail(errorMessage);
        publish(state);
    }

    /** "Cook 1st · Already cooking" or "Cook 2nd · Waiting to start". */
    static String label(PrioritizedOrder order) {
        String reason = order.isAlreadyCooking() ? "Already cooking" : "Waiting to start";
        return "Cook " + ordinal(order.getRank()) + " · " + reason;
    }

    /** 1st, 2nd, 3rd, 4th, ..., 11th, 12th, 13th, ..., 21st, 22nd, ... */
    static String ordinal(int number) {
        int lastTwo = number % 100;
        if (lastTwo >= 11 && lastTwo <= 13) {
            return number + "th";
        }
        switch (number % 10) {
            case 1:
                return number + "st";
            case 2:
                return number + "nd";
            case 3:
                return number + "rd";
            default:
                return number + "th";
        }
    }

    private void publish(OrderBoardState state) {
        board.setState(state);
        board.notifyStateChanged();
    }
}
