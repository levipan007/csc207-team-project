package interface_adapter.analysis.order_priority;

import interface_adapter.ordering.order_board.OrderBoardState;
import interface_adapter.ordering.order_board.OrderBoardViewModel;
import interface_adapter.ordering.order_board.OrderTicketRow;
import interface_adapter.session.CurrentSession;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import use_case.analysis.order_priority.OrderPriorityInputData;
import use_case.analysis.order_priority.OrderPriorityOutputData;
import use_case.analysis.order_priority.PrioritizedOrder;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class OrderPriorityAdaptersTest {
    private static final Instant NOON = Instant.parse("2026-12-07T17:00:00Z");

    @Test
    void controllerAsksForTheLoggedInTruck() {
        List<OrderPriorityInputData> requests = new ArrayList<>();
        CurrentSession session = new CurrentSession();
        session.logIn("owner-1", "truck-1");

        new OrderPriorityController(requests::add, session).execute();

        assertEquals(1, requests.size());
        assertEquals("truck-1", requests.get(0).getTruckId());
    }

    @Test
    void successLabelsQueuedTicketsAndClearsTheOthers() {
        OrderBoardViewModel board = boardWith(
                ticket("cooking", 2).withPriority(5, "old label"),
                ticket("placed", 3),
                ticket("ready", 1).withPriority(1, "Cook 1st · Already cooking"));
        board.getState().succeed("Order #3 placed.");
        int[] notified = {0};
        board.addListener(() -> notified[0]++);

        new OrderPriorityPresenter(board).prepareSuccessView(new OrderPriorityOutputData(List.of(
                new PrioritizedOrder("cooking", 2, 1, true),
                new PrioritizedOrder("placed", 3, 2, false))));

        List<OrderTicketRow> tickets = board.getState().getTickets();
        assertEquals(1, tickets.get(0).getPriorityRank());
        assertEquals("Cook 1st · Already cooking", tickets.get(0).getPriorityReason());
        assertEquals(2, tickets.get(1).getPriorityRank());
        assertEquals("Cook 2nd · Waiting to start", tickets.get(1).getPriorityReason());
        assertEquals(0, tickets.get(2).getPriorityRank());
        assertEquals("", tickets.get(2).getPriorityReason());
        assertEquals("Order #3 placed.", board.getState().getMessage());
        assertFalse(board.getState().isError());
        assertEquals(1, notified[0]);
    }

    @Test
    void successKeepsAnErrorTheBoardWasAlreadyShowing() {
        OrderBoardViewModel board = boardWith(ticket("placed", 1));
        board.getState().fail("Could not start cooking.");

        new OrderPriorityPresenter(board).prepareSuccessView(new OrderPriorityOutputData(List.of(
                new PrioritizedOrder("placed", 1, 1, false))));

        assertTrue(board.getState().isError());
        assertEquals("Could not start cooking.", board.getState().getMessage());
        assertEquals(1, board.getState().getTickets().get(0).getPriorityRank());
    }

    @Test
    void failKeepsTheTicketsButClearsTheirOldLabels() {
        // The order was just marked ready, then ranking failed: its old label is no longer true.
        OrderBoardViewModel board = boardWith(
                new OrderTicketRow("ready", 1, List.of("1 × Taco"), "Ready", "READY", NOON)
                        .withPriority(1, "Cook 1st · Already cooking"));
        int[] notified = {0};
        board.addListener(() -> notified[0]++);

        new OrderPriorityPresenter(board).prepareFailView("Could not read the orders.");

        assertTrue(board.getState().isError());
        assertEquals("Could not read the orders.", board.getState().getMessage());
        List<OrderTicketRow> tickets = board.getState().getTickets();
        assertEquals(1, tickets.size());
        assertEquals("ready", tickets.get(0).getOrderId());
        assertEquals(0, tickets.get(0).getPriorityRank());
        assertEquals("", tickets.get(0).getPriorityReason());
        assertEquals(1, notified[0]);
    }

    @Test
    void refresherRanksOnEveryBoardChangeButIgnoresItsOwnLabels() {
        OrderBoardViewModel board = boardWith(ticket("placed", 1));
        int[] ranked = {0};
        // Like the real presenter, ranking puts labels on the board, which tells the listeners again.
        OrderPriorityRefresher refresher = new OrderPriorityRefresher(() -> {
            ranked[0]++;
            board.notifyStateChanged();
        });
        board.addListener(refresher);

        board.notifyStateChanged();
        board.notifyStateChanged();

        assertEquals(2, ranked[0]);
    }

    @Test
    void refresherCanRankAgainAfterAFailedRanking() {
        int[] ranked = {0};
        OrderPriorityRefresher refresher = new OrderPriorityRefresher(() -> {
            ranked[0]++;
            throw new IllegalStateException("ranking failed");
        });

        assertThrows(IllegalStateException.class, refresher::stateChanged);
        assertThrows(IllegalStateException.class, refresher::stateChanged);
        assertEquals(2, ranked[0]);
    }

    @Test
    void ordinalsUseTheRightEnding() {
        assertEquals("1st", OrderPriorityPresenter.ordinal(1));
        assertEquals("2nd", OrderPriorityPresenter.ordinal(2));
        assertEquals("3rd", OrderPriorityPresenter.ordinal(3));
        assertEquals("4th", OrderPriorityPresenter.ordinal(4));
        assertEquals("11th", OrderPriorityPresenter.ordinal(11));
        assertEquals("12th", OrderPriorityPresenter.ordinal(12));
        assertEquals("13th", OrderPriorityPresenter.ordinal(13));
        assertEquals("21st", OrderPriorityPresenter.ordinal(21));
        assertEquals("22nd", OrderPriorityPresenter.ordinal(22));
        assertEquals("23rd", OrderPriorityPresenter.ordinal(23));
        assertEquals("111th", OrderPriorityPresenter.ordinal(111));
    }

    private static OrderBoardViewModel boardWith(OrderTicketRow... tickets) {
        OrderBoardViewModel board = new OrderBoardViewModel();
        OrderBoardState state = new OrderBoardState();
        state.setTickets(List.of(tickets));
        board.setState(state);
        return board;
    }

    private static OrderTicketRow ticket(String orderId, int number) {
        return new OrderTicketRow(orderId, number, List.of("1 × Taco"), "Placed", "PLACED", NOON);
    }
}
