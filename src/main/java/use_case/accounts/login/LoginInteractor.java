package use_case.accounts.login;

import entity.Owner;
import entity.Truck;
import use_case.accounts.PasswordHasher;
import use_case.shared.DataAccessException;

/** Checks a username and password and opens the owner's truck. */
public class LoginInteractor implements LoginInputBoundary {
    // Same message for an unknown username and a wrong password,
    // so the screen does not tell strangers which usernames exist.
    static final String WRONG_LOGIN = "Wrong username or password.";

    private final LoginDataAccessInterface dataAccess;
    private final PasswordHasher passwordHasher;
    private final LoginOutputBoundary presenter;

    public LoginInteractor(LoginDataAccessInterface dataAccess, PasswordHasher passwordHasher,
                           LoginOutputBoundary presenter) {
        this.dataAccess = dataAccess;
        this.passwordHasher = passwordHasher;
        this.presenter = presenter;
    }

    @Override
    public void execute(LoginInputData input) {
        if (input == null || input.getUsername() == null || input.getUsername().isBlank()
                || input.getPassword() == null || input.getPassword().isEmpty()) {
            presenter.prepareFailView("Enter your username and password.");
            return;
        }
        String username = input.getUsername().trim().toLowerCase();

        Owner owner;
        Truck truck;
        try {
            owner = dataAccess.getByUsername(username);
            if (owner == null || !passwordHasher.matches(input.getPassword(), owner.getPasswordHash())) {
                presenter.prepareFailView(WRONG_LOGIN);
                return;
            }
            truck = dataAccess.getTruck(owner.getTruckId());
        }
        catch (DataAccessException exception) {
            presenter.prepareFailView("Could not load the accounts. Please try again.");
            return;
        }

        String truckName = "";
        String cuisine = "";
        if (truck != null) {
            truckName = truck.getName();
            cuisine = truck.getCuisine();
        }
        presenter.prepareSuccessView(new LoginOutputData(owner.getId(), owner.getTruckId(),
                owner.getUsername(), owner.getDisplayName(), truckName, owner.getEmail(), cuisine));
    }

    @Override
    public void switchToSignUpView() {
        presenter.switchToSignUpView();
    }
}
