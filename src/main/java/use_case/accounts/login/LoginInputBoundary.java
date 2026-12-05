package use_case.accounts.login;

/** Called by the login controller. */
public interface LoginInputBoundary {
    void execute(LoginInputData inputData);

    /** The owner has no account yet and wants the sign up screen. */
    void switchToSignUpView();
}
