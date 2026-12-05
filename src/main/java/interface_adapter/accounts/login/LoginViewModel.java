package interface_adapter.accounts.login;

import java.util.ArrayList;
import java.util.List;

/** The view model for the login screen. */
public class LoginViewModel {
    public static final String VIEW_NAME = "log in";

    private final List<LoginViewModelListener> listeners = new ArrayList<>();
    private LoginState state = new LoginState();

    public LoginState getState() {
        return state;
    }

    public void setState(LoginState state) {
        this.state = state;
    }

    public void addListener(LoginViewModelListener listener) {
        listeners.add(listener);
    }

    public void notifyStateChanged() {
        for (LoginViewModelListener listener : new ArrayList<>(listeners)) {
            listener.stateChanged();
        }
    }
}
