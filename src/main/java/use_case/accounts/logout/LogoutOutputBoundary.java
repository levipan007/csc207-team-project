package use_case.accounts.logout;

/** Implemented by the logout presenter. */
public interface LogoutOutputBoundary {
    void prepareSuccessView(LogoutOutputData outputData);
}
