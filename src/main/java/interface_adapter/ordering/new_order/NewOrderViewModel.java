package interface_adapter.ordering.new_order;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/** The new-order screen's state. Presenters change it, then notify the screen. */
public final class NewOrderViewModel {
    private final List<NewOrderViewModelListener> listeners = new ArrayList<>();
    private NewOrderState state = new NewOrderState();

    public NewOrderState getState() { return state; }

    public void setState(NewOrderState value) { state = Objects.requireNonNull(value); }

    public void addListener(NewOrderViewModelListener listener) { listeners.add(Objects.requireNonNull(listener)); }

    public void notifyStateChanged() {
        for (NewOrderViewModelListener listener : new ArrayList<>(listeners)) {
            listener.stateChanged();
        }
    }
}
