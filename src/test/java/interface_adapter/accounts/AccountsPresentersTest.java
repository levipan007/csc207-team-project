package interface_adapter.accounts;

import interface_adapter.ViewManagerModel;
import interface_adapter.accounts.edit_profile.EditProfilePresenter;
import interface_adapter.accounts.edit_truck.EditTruckPresenter;
import interface_adapter.accounts.logged_in.LoggedInState;
import interface_adapter.accounts.logged_in.LoggedInViewModel;
import interface_adapter.accounts.login.LoginPresenter;
import interface_adapter.accounts.login.LoginViewModel;
import interface_adapter.accounts.logout.LogoutPresenter;
import interface_adapter.accounts.sign_up.SignUpPresenter;
import interface_adapter.accounts.sign_up.SignUpViewModel;
import interface_adapter.session.CurrentSession;
import org.junit.jupiter.api.Test;
import use_case.accounts.edit_profile.EditProfileOutputData;
import use_case.accounts.edit_truck.EditTruckOutputData;
import use_case.accounts.login.LoginOutputData;
import use_case.accounts.logout.LogoutOutputData;
import use_case.accounts.sign_up.SignUpOutputData;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AccountsPresentersTest {
    private final ViewManagerModel viewManagerModel = new ViewManagerModel();
    private final LoginViewModel loginViewModel = new LoginViewModel();
    private final SignUpViewModel signUpViewModel = new SignUpViewModel();
    private final LoggedInViewModel loggedInViewModel = new LoggedInViewModel();
    private final CurrentSession session = new CurrentSession();

    @Test
    void signUpSuccessGoesToLoginWithTheUsername() {
        SignUpPresenter presenter = new SignUpPresenter(viewManagerModel, signUpViewModel, loginViewModel);
        presenter.prepareFailView("Passwords do not match.");
        assertEquals("Passwords do not match.", signUpViewModel.getState().getSignUpError());

        presenter.prepareSuccessView(new SignUpOutputData("talha", "Taco Time"));
        assertEquals(LoginViewModel.VIEW_NAME, viewManagerModel.getCurrentViewName());
        assertEquals("talha", loginViewModel.getState().getUsername());
        assertFalse(loginViewModel.getState().isError());
        assertEquals("", signUpViewModel.getState().getSignUpError());
    }

    @Test
    void loginStartsTheSessionAndLogoutEndsIt() {
        LoginPresenter login = new LoginPresenter(viewManagerModel, loggedInViewModel, loginViewModel, session);
        login.prepareFailView("Wrong username or password.");
        assertTrue(loginViewModel.getState().isError());
        assertFalse(session.isLoggedIn());

        login.prepareSuccessView(new LoginOutputData("o1", "t1", "talha", "Talha", "Taco Time"));
        assertTrue(session.isLoggedIn());
        assertEquals("t1", session.getTruckId());
        assertEquals(LoggedInViewModel.VIEW_NAME, viewManagerModel.getCurrentViewName());
        assertEquals("Taco Time", loggedInViewModel.getState().getTruckName());
        assertEquals(LoggedInState.ALL, loggedInViewModel.getState().getChangedPart());
        assertEquals("", loginViewModel.getState().getMessage());

        new LogoutPresenter(viewManagerModel, loggedInViewModel, loginViewModel, session)
                .prepareSuccessView(new LogoutOutputData("talha"));
        assertFalse(session.isLoggedIn());
        assertEquals(LoginViewModel.VIEW_NAME, viewManagerModel.getCurrentViewName());
        assertEquals("talha", loginViewModel.getState().getUsername());
        assertEquals("", loggedInViewModel.getState().getTruckName());
    }

    @Test
    void editPresentersUpdateTheSettingsTab() {
        EditProfilePresenter profile = new EditProfilePresenter(loggedInViewModel);
        profile.prepareSuccessView(new EditProfileOutputData("Talha Efe", "talha@mail.com"));
        assertEquals("Talha Efe", loggedInViewModel.getState().getDisplayName());
        assertEquals("Profile saved.", loggedInViewModel.getState().getMessage());
        assertEquals(LoggedInState.PROFILE, loggedInViewModel.getState().getChangedPart());

        EditTruckPresenter truck = new EditTruckPresenter(loggedInViewModel);
        truck.prepareFailView("Truck name is required.");
        assertTrue(loggedInViewModel.getState().isError());
        truck.prepareSuccessView(new EditTruckOutputData("Taco Palace", "Mexican"));
        assertEquals("Taco Palace", loggedInViewModel.getState().getTruckName());
        assertEquals(LoggedInState.TRUCK, loggedInViewModel.getState().getChangedPart());
        assertFalse(loggedInViewModel.getState().isError());
    }

    @Test
    void switchingScreensGoesThroughTheViewManager() {
        new LoginPresenter(viewManagerModel, loggedInViewModel, loginViewModel, session).switchToSignUpView();
        assertEquals(SignUpViewModel.VIEW_NAME, viewManagerModel.getCurrentViewName());
        new SignUpPresenter(viewManagerModel, signUpViewModel, loginViewModel).switchToLoginView();
        assertEquals(LoginViewModel.VIEW_NAME, viewManagerModel.getCurrentViewName());
    }
}
