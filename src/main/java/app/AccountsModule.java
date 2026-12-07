package app;

import data_access.AccountDataAccess;
import data_access.JsonAccountDataAccessObject;
import interface_adapter.ViewManagerModel;
import interface_adapter.accounts.edit_profile.EditProfileController;
import interface_adapter.accounts.edit_profile.EditProfilePresenter;
import interface_adapter.accounts.edit_truck.EditTruckController;
import interface_adapter.accounts.edit_truck.EditTruckPresenter;
import interface_adapter.accounts.logged_in.LoggedInState;
import interface_adapter.accounts.logged_in.LoggedInViewModel;
import interface_adapter.accounts.login.LoginController;
import interface_adapter.accounts.login.LoginPresenter;
import interface_adapter.accounts.login.LoginViewModel;
import interface_adapter.accounts.logout.LogoutController;
import interface_adapter.accounts.logout.LogoutPresenter;
import interface_adapter.accounts.sign_up.SignUpController;
import interface_adapter.accounts.sign_up.SignUpPresenter;
import interface_adapter.accounts.sign_up.SignUpViewModel;
import java.util.Objects;
import java.util.function.Consumer;
import javax.swing.JPanel;
import javax.swing.JTabbedPane;
import security.Pbkdf2PasswordHasher;
import use_case.accounts.PasswordHasher;
import use_case.accounts.edit_profile.EditProfileInteractor;
import use_case.accounts.edit_truck.EditTruckInteractor;
import use_case.accounts.login.LoginInteractor;
import use_case.accounts.logout.LogoutInteractor;
import use_case.accounts.sign_up.SignUpInteractor;
import view.accounts.LoginView;
import view.accounts.SettingsView;
import view.accounts.SignUpView;

/**
 * Wires accounts and the truck profile (Talha): the sign up, login, logout, edit
 * profile and edit truck use cases, their screens, and the "Settings" tab.
 */
public final class AccountsModule implements AppModule {
    private final AppContext context;
    private final AccountDataAccess accountDataAccess;
    private final PasswordHasher passwordHasher = new Pbkdf2PasswordHasher();
    private final LoginViewModel loginViewModel = new LoginViewModel();
    private final SignUpViewModel signUpViewModel = new SignUpViewModel();
    private final LoggedInViewModel loggedInViewModel = new LoggedInViewModel();
    private ViewManagerModel viewManagerModel;
    private LogoutController logoutController;

    public AccountsModule(AppContext context) {
        this.context = Objects.requireNonNull(context);
        this.accountDataAccess = new JsonAccountDataAccessObject(context.getDataDirectory());
    }

    /** Adds the login and sign up screens to the app's card panel. */
    public void addAccountViews(JPanel views, ViewManagerModel viewManagerModel) {
        this.viewManagerModel = viewManagerModel;

        SignUpController signUpController = new SignUpController(new SignUpInteractor(accountDataAccess,
                passwordHasher, new SignUpPresenter(viewManagerModel, signUpViewModel, loginViewModel)));
        LoginController loginController = new LoginController(new LoginInteractor(accountDataAccess,
                passwordHasher, new LoginPresenter(viewManagerModel, loggedInViewModel, loginViewModel,
                context.getSession())));

        views.add(new LoginView(loginViewModel, loginController), LoginViewModel.VIEW_NAME);
        views.add(new SignUpView(signUpViewModel, signUpController), SignUpViewModel.VIEW_NAME);
    }

    /** The logged-in truck's name, shown in the app bar. */
    public String getTruckName() {
        return loggedInViewModel.getState().getTruckName();
    }

    /**
     * Calls the listener with the truck name whenever the logged-in state changes,
     * so the app bar shows a rename from Settings straight away.
     */
    public void onTruckNameChanged(Consumer<String> listener) {
        Objects.requireNonNull(listener);
        loggedInViewModel.addListener(() -> listener.accept(getTruckName()));
    }

    /** Logs the current owner out, as the Settings "Log out" button does. Does nothing in development mode. */
    public void logOut() {
        if (logoutController != null) {
            logoutController.execute(loggedInViewModel.getState().getUsername());
        }
    }

    @Override
    public void addTabs(JTabbedPane tabs) {
        logoutController = null;
        if (viewManagerModel != null) {
            logoutController = new LogoutController(new LogoutInteractor(new LogoutPresenter(
                    viewManagerModel, loggedInViewModel, loginViewModel, context.getSession())));
        }
        else {
            // Development mode (--truck-id): nobody went through the login screen.
            LoggedInState state = loggedInViewModel.getState();
            state.setDisplayName("Developer");
            state.setTruckName(context.getSession().getTruckId());
        }
        EditProfileController editProfileController = new EditProfileController(new EditProfileInteractor(
                accountDataAccess, new EditProfilePresenter(loggedInViewModel)), context.getSession());
        EditTruckController editTruckController = new EditTruckController(new EditTruckInteractor(
                accountDataAccess, new EditTruckPresenter(loggedInViewModel)), context.getSession());
        tabs.addTab("Settings", new SettingsView(loggedInViewModel, editProfileController, editTruckController,
                logoutController));
    }
}
