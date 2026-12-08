package interface_adapter.analysis.order_priority;

import interface_adapter.ordering.order_board.OrderBoardViewModelListener;

/**
 * Ranks the open orders again whenever the order board changes: an order is placed,
 * started, marked ready, finished, cancelled or reloaded.
 *
 * <p>Putting the labels on the board changes the board too. That change arrives while
 * the ranking is still running, so it is ignored; otherwise ranking would never stop.
 */
public final class OrderPriorityRefresher implements OrderBoardViewModelListener {
    private final Runnable rank;
    private boolean ranking;

    /** @param rank asks for the ranking, e.g. {@code controller::execute} */
    public OrderPriorityRefresher(Runnable rank) {
        this.rank = rank;
    }

    @Override
    public void stateChanged() {
        if (ranking) {
            return;
        }
        ranking = true;
        try {
            rank.run();
        }
        finally {
            ranking = false;
        }
    }
}
