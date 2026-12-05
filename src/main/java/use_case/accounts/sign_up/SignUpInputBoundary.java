package use_case.accounts.sign_up;

/** Called by the sign up controller. */
public interface SignUpInputBoundary {
    void execute(SignUpInputData inputData);

    /** The owner already has an account and wants the login screen. */
    void switchToLoginView();
}
