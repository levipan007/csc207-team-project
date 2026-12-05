package interface_adapter.accounts.logged_in;

/** A screen that redraws when the logged-in owner changes. */
public interface LoggedInViewModelListener {
    void stateChanged();
}
