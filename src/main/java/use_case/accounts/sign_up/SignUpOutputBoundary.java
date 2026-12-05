package use_case.accounts.sign_up;

/** Implemented by the sign up presenter. */
public interface SignUpOutputBoundary {
    void prepareSuccessView(SignUpOutputData outputData);

    void prepareFailView(String errorMessage);

    void switchToLoginView();
}
