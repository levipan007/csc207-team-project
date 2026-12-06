package interface_adapter.accounts.sign_up;

import use_case.accounts.sign_up.SignUpInputBoundary;
import use_case.accounts.sign_up.SignUpInputData;

/** Turns the sign up form into a request for the sign up use case. */
public class SignUpController {
    private final SignUpInputBoundary interactor;

    public SignUpController(SignUpInputBoundary interactor) {
        this.interactor = interactor;
    }

    public void execute(String username, String password, String repeatPassword, String displayName,
                        String email, String truckName, String cuisine) {
        interactor.execute(new SignUpInputData(username, password, repeatPassword, displayName,
                email, truckName, cuisine));
    }

    public void switchToLoginView() {
        interactor.switchToLoginView();
    }
}
