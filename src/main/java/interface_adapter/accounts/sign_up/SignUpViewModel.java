package interface_adapter.accounts.sign_up;

import java.util.ArrayList;
import java.util.List;

/** The view model for the sign up screen. */
public class SignUpViewModel {
    public static final String VIEW_NAME = "sign up";

    private final List<SignUpViewModelListener> listeners = new ArrayList<>();
    private SignUpState state = new SignUpState();

    public SignUpState getState() {
        return state;
    }

    public void setState(SignUpState state) {
        this.state = state;
    }

    public void addListener(SignUpViewModelListener listener) {
        listeners.add(listener);
    }

    public void notifyStateChanged() {
        for (SignUpViewModelListener listener : new ArrayList<>(listeners)) {
            listener.stateChanged();
        }
    }
}
