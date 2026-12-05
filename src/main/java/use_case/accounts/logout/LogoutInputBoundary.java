package use_case.accounts.logout;

/** Called by the logout controller. */
public interface LogoutInputBoundary {
    /** After this runs, nobody is logged in. */
    void execute(LogoutInputData inputData);
}
