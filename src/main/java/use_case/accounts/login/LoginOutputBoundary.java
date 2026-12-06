package use_case.accounts.login;

/** Implemented by the login presenter. */
public interface LoginOutputBoundary {
    void prepareSuccessView(LoginOutputData outputData);

    void prepareFailView(String errorMessage);

    void switchToSignUpView();
}
