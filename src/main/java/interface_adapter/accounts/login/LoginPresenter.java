package interface_adapter.accounts.login;

import interface_adapter.ViewManagerModel;
import interface_adapter.accounts.logged_in.LoggedInState;
import interface_adapter.accounts.logged_in.LoggedInViewModel;
import interface_adapter.accounts.sign_up.SignUpViewModel;
import interface_adapter.session.CurrentSession;
import use_case.accounts.login.LoginOutputBoundary;
import use_case.accounts.login.LoginOutputData;

/**
 * On success, starts the shared session (so every other screen uses this owner's
 * truck), fills in the logged-in state and switches to the app.
 */
public class LoginPresenter implements LoginOutputBoundary {
    private final ViewManagerModel viewManagerModel;
    private final LoggedInViewModel loggedInViewModel;
    private final LoginViewModel loginViewModel;
    private final CurrentSession session;

    public LoginPresenter(ViewManagerModel viewManagerModel, LoggedInViewModel loggedInViewModel,
                          LoginViewModel loginViewModel, CurrentSession session) {
        this.viewManagerModel = viewManagerModel;
        this.loggedInViewModel = loggedInViewModel;
        this.loginViewModel = loginViewModel;
        this.session = session;
    }

    @Override
    public void prepareSuccessView(LoginOutputData outputData) {
        session.logIn(outputData.getOwnerId(), outputData.getTruckId());

        LoggedInState loggedInState = loggedInViewModel.getState();
        loggedInState.setUsername(outputData.getUsername());
        loggedInState.setDisplayName(outputData.getDisplayName());
        loggedInState.setTruckName(outputData.getTruckName());
        loggedInState.setEmail(outputData.getEmail());
        loggedInState.setCuisine(outputData.getCuisine());
        loggedInState.setMessage("");
        loggedInState.setChangedPart(LoggedInState.ALL);
        loggedInViewModel.notifyStateChanged();

        // Clear the login screen for next time.
        loginViewModel.setState(new LoginState());
        loginViewModel.notifyStateChanged();

        viewManagerModel.setState(LoggedInViewModel.VIEW_NAME);
        viewManagerModel.notifyViewChanged();
    }

    @Override
    public void prepareFailView(String errorMessage) {
        loginViewModel.getState().setLoginError(errorMessage);
        loginViewModel.notifyStateChanged();
    }

    @Override
    public void switchToSignUpView() {
        viewManagerModel.setState(SignUpViewModel.VIEW_NAME);
        viewManagerModel.notifyViewChanged();
    }
}
