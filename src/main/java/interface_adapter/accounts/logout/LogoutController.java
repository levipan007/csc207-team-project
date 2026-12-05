package interface_adapter.accounts.logout;

import use_case.accounts.logout.LogoutInputBoundary;
import use_case.accounts.logout.LogoutInputData;

/** Starts the logout use case. */
public class LogoutController {
    private final LogoutInputBoundary interactor;

    public LogoutController(LogoutInputBoundary interactor) {
        this.interactor = interactor;
    }

    public void execute(String username) {
        interactor.execute(new LogoutInputData(username));
    }
}
