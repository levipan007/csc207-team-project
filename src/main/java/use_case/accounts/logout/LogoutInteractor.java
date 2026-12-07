package use_case.accounts.logout;

import use_case.shared.DataAccessException;

/**
 * Logs the owner out. Same idea as the logout use case from the ca-login lab.
 * Our "current user" is the shared CurrentSession in the interface adapter layer
 * (the team decided this in PR #8), so the presenter ends it, not a DAO.
 */
public class LogoutInteractor implements LogoutInputBoundary {
    private final LogoutOutputBoundary presenter;
    private final LogoutDataAccessInterface dataAccess;

    public LogoutInteractor(LogoutOutputBoundary presenter) {
        this(presenter, new LogoutDataAccessInterface() { });
    }

    /** @param dataAccess ends the storage's login too, e.g. the Supabase Auth session */
    public LogoutInteractor(LogoutOutputBoundary presenter, LogoutDataAccessInterface dataAccess) {
        this.presenter = presenter;
        this.dataAccess = dataAccess;
    }

    @Override
    public void execute(LogoutInputData inputData) {
        String username = "";
        if (inputData != null && inputData.getUsername() != null) {
            username = inputData.getUsername();
        }
        try {
            dataAccess.endSession();
        }
        catch (DataAccessException exception) {
            // The local session still ends; a server session expires on its own.
        }
        presenter.prepareSuccessView(new LogoutOutputData(username));
    }
}
