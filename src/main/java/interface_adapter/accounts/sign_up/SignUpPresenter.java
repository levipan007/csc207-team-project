package interface_adapter.accounts.sign_up;

import interface_adapter.ViewManagerModel;
import interface_adapter.accounts.login.LoginState;
import interface_adapter.accounts.login.LoginViewModel;
import use_case.accounts.sign_up.SignUpOutputBoundary;
import use_case.accounts.sign_up.SignUpOutputData;

/** After a successful sign up, goes to the login screen with the new username filled in. */
public class SignUpPresenter implements SignUpOutputBoundary {
    private final ViewManagerModel viewManagerModel;
    private final SignUpViewModel signUpViewModel;
    private final LoginViewModel loginViewModel;

    public SignUpPresenter(ViewManagerModel viewManagerModel, SignUpViewModel signUpViewModel,
                           LoginViewModel loginViewModel) {
        this.viewManagerModel = viewManagerModel;
        this.signUpViewModel = signUpViewModel;
        this.loginViewModel = loginViewModel;
    }

    @Override
    public void prepareSuccessView(SignUpOutputData outputData) {
        LoginState loginState = loginViewModel.getState();
        loginState.setUsername(outputData.getUsername());
        loginState.setMessage("Account created for " + outputData.getTruckName() + ". Log in to continue.");
        loginViewModel.notifyStateChanged();

        // Empty form next time someone signs up.
        signUpViewModel.setState(new SignUpState());
        signUpViewModel.notifyStateChanged();

        viewManagerModel.setState(LoginViewModel.VIEW_NAME);
        viewManagerModel.notifyViewChanged();
    }

    @Override
    public void prepareFailView(String errorMessage) {
        signUpViewModel.getState().setSignUpError(errorMessage);
        signUpViewModel.notifyStateChanged();
    }

    @Override
    public void switchToLoginView() {
        signUpViewModel.setState(new SignUpState());
        signUpViewModel.notifyStateChanged();
        viewManagerModel.setState(LoginViewModel.VIEW_NAME);
        viewManagerModel.notifyViewChanged();
    }
}
