package interface_adapter.accounts.logged_in;

import java.util.ArrayList;
import java.util.List;

/** The view model for the logged-in part of the app (the tabs). */
public class LoggedInViewModel {
    public static final String VIEW_NAME = "logged in";

    private final List<LoggedInViewModelListener> listeners = new ArrayList<>();
    private LoggedInState state = new LoggedInState();

    public LoggedInState getState() {
        return state;
    }

    public void setState(LoggedInState state) {
        this.state = state;
    }

    public void addListener(LoggedInViewModelListener listener) {
        listeners.add(listener);
    }

    public void notifyStateChanged() {
        for (LoggedInViewModelListener listener : new ArrayList<>(listeners)) {
            listener.stateChanged();
        }
    }
}
