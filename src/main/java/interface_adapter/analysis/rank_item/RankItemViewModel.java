package interface_adapter.analysis.rank_item;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Holds what the analysis view shows for rank items. The presenter sets the
 * state and calls {@link #notifyStateChanged()}; the view listens and redraws.
 */
public final class RankItemViewModel {
    private final List<RankItemViewModelListener> listeners = new ArrayList<>();
    private RankItemState state = new RankItemState();

    public RankItemState getState() { return state; }
    public void setState(RankItemState value) { state = Objects.requireNonNull(value); }
    public void addListener(RankItemViewModelListener listener) { listeners.add(Objects.requireNonNull(listener)); }
    public void removeListener(RankItemViewModelListener listener) { listeners.remove(listener); }

    /** Tells every listener to redraw from the current state. */
    public void notifyStateChanged() {
        // Loop over a copy so a listener can add or remove listeners without crashing the loop.
        for (RankItemViewModelListener listener : new ArrayList<>(listeners)) {
            listener.stateChanged();
        }
    }
}
