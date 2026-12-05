package interface_adapter.accounts.logout;

import interface_adapter.ViewManagerModel;
import interface_adapter.accounts.logged_in.LoggedInViewModel;
import interface_adapter.accounts.logged_in.LoggedInState;
import interface_adapter.accounts.login.LoginState;
import interface_adapter.accounts.login.LoginViewModel;
import interface_adapter.session.CurrentSession;
import use_case.accounts.logout.LogoutOutputBoundary;
import use_case.accounts.logout.LogoutOutputData;

/** Ends the session and goes back to the login screen with the username filled in. */
public class LogoutPresenter implements LogoutOutputBoundary {
    private final ViewManagerModel viewManagerModel;
    private final LoggedInViewModel loggedInViewModel;
    private final LoginViewModel loginViewModel;
    private final CurrentSession session;

    public LogoutPresenter(ViewManagerModel viewManagerModel, LoggedInViewModel loggedInViewModel,
                           LoginViewModel loginViewModel, CurrentSession session) {
        this.viewManagerModel = viewManagerModel;
        this.loggedInViewModel = loggedInViewModel;
        this.loginViewModel = loginViewModel;
        this.session = session;
    }

    @Override
    public void prepareSuccessView(LogoutOutputData outputData) {
        session.logOut();

        loggedInViewModel.setState(new LoggedInState());
        loggedInViewModel.notifyStateChanged();

        LoginState loginState = new LoginState();
        loginState.setUsername(outputData.getUsername());
        loginState.setMessage("You have logged out.");
        loginViewModel.setState(loginState);
        loginViewModel.notifyStateChanged();

        viewManagerModel.setState(LoginViewModel.VIEW_NAME);
        viewManagerModel.notifyViewChanged();
    }
}
