package interface_adapter.accounts.login;

import use_case.accounts.login.LoginInputBoundary;
import use_case.accounts.login.LoginInputData;

/** Sends the typed username and password to the login use case. */
public class LoginController {
    private final LoginInputBoundary interactor;

    public LoginController(LoginInputBoundary interactor) {
        this.interactor = interactor;
    }

    public void execute(String username, String password) {
        interactor.execute(new LoginInputData(username, password));
    }

    public void switchToSignUpView() {
        interactor.switchToSignUpView();
    }
}
