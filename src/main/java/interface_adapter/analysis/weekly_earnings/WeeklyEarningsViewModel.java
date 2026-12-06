package interface_adapter.analysis.weekly_earnings;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Holds what the weekly earnings view shows. The presenter sets the state and
 * calls {@link #notifyStateChanged()}; the view listens and redraws.
 */
public final class WeeklyEarningsViewModel {
    private final List<WeeklyEarningsViewModelListener> listeners = new ArrayList<>();
    private WeeklyEarningsState state = new WeeklyEarningsState();

    public WeeklyEarningsState getState() { return state; }
    public void setState(WeeklyEarningsState value) { state = Objects.requireNonNull(value); }
    public void addListener(WeeklyEarningsViewModelListener listener) { listeners.add(Objects.requireNonNull(listener)); }
    public void removeListener(WeeklyEarningsViewModelListener listener) { listeners.remove(listener); }

    /** Tells every listener to redraw from the current state. */
    public void notifyStateChanged() {
        // Loop over a copy so a listener can add or remove listeners without crashing the loop.
        for (WeeklyEarningsViewModelListener listener : new ArrayList<>(listeners)) {
            listener.stateChanged();
        }
    }
}
