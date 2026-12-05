package use_case.accounts.logout;

/**
 * Logs the owner out. Same idea as the logout use case from the ca-login lab.
 * Our "current user" is the shared CurrentSession in the interface adapter layer
 * (the team decided this in PR #8), so the presenter ends it, not a DAO.
 */
public class LogoutInteractor implements LogoutInputBoundary {
    private final LogoutOutputBoundary presenter;

    public LogoutInteractor(LogoutOutputBoundary presenter) {
        this.presenter = presenter;
    }

    @Override
    public void execute(LogoutInputData inputData) {
        String username = "";
        if (inputData != null && inputData.getUsername() != null) {
            username = inputData.getUsername();
        }
        presenter.prepareSuccessView(new LogoutOutputData(username));
    }
}
