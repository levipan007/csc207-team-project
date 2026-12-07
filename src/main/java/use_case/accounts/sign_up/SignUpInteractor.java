package use_case.accounts.sign_up;

import entity.Owner;
import entity.Truck;
import java.util.UUID;
import java.util.function.Supplier;
import use_case.accounts.PasswordHasher;
import use_case.shared.DataAccessException;

/**
 * Creates a new owner account and their truck.
 * The raw password is hashed here and never saved. Storage that checks passwords
 * itself (Supabase Auth) also gets the raw password, to register it there.
 */
public class SignUpInteractor implements SignUpInputBoundary {
    public static final int MIN_PASSWORD_LENGTH = 8;

    private final SignUpDataAccessInterface dataAccess;
    private final PasswordHasher passwordHasher;
    private final SignUpOutputBoundary presenter;
    private final Supplier<String> idSupplier;

    public SignUpInteractor(SignUpDataAccessInterface dataAccess, PasswordHasher passwordHasher,
                            SignUpOutputBoundary presenter) {
        this(dataAccess, passwordHasher, presenter, () -> UUID.randomUUID().toString());
    }

    /** Tests pass their own ID supplier so the IDs are predictable. */
    public SignUpInteractor(SignUpDataAccessInterface dataAccess, PasswordHasher passwordHasher,
                            SignUpOutputBoundary presenter, Supplier<String> idSupplier) {
        this.dataAccess = dataAccess;
        this.passwordHasher = passwordHasher;
        this.presenter = presenter;
        this.idSupplier = idSupplier;
    }

    @Override
    public void execute(SignUpInputData input) {
        if (input == null) {
            presenter.prepareFailView("Sign up details are required.");
            return;
        }
        String error = findMissingField(input);
        if (error == null) {
            error = checkPassword(input.getPassword(), input.getRepeatPassword());
        }
        if (error != null) {
            presenter.prepareFailView(error);
            return;
        }

        String username = input.getUsername().trim().toLowerCase();
        String ownerId = idSupplier.get();
        String truckId = idSupplier.get();
        Owner owner;
        Truck truck;
        try {
            if (dataAccess.existsByUsername(username)) {
                presenter.prepareFailView("Username \"" + username + "\" is already taken.");
                return;
            }
            // Owner and Truck check the rest (username format, email, names).
            owner = new Owner(ownerId, username, passwordHasher.hash(input.getPassword()),
                    input.getDisplayName(), input.getEmail(), truckId);
            truck = new Truck(truckId, ownerId, input.getTruckName(), input.getCuisine());
            dataAccess.save(owner, truck, input.getPassword());
        }
        catch (IllegalArgumentException exception) {
            presenter.prepareFailView(exception.getMessage());
            return;
        }
        catch (DataAccessException exception) {
            presenter.prepareFailView("Could not save the account. Please try again.");
            return;
        }
        presenter.prepareSuccessView(new SignUpOutputData(owner.getUsername(), truck.getName()));
    }

    @Override
    public void switchToLoginView() {
        presenter.switchToLoginView();
    }

    private static String findMissingField(SignUpInputData input) {
        if (isBlank(input.getUsername())) {
            return "Username is required.";
        }
        if (input.getPassword() == null || input.getPassword().isEmpty()) {
            return "Password is required.";
        }
        if (isBlank(input.getDisplayName())) {
            return "Your name is required.";
        }
        if (isBlank(input.getTruckName())) {
            return "Truck name is required.";
        }
        return null;
    }

    private static String checkPassword(String password, String repeatPassword) {
        if (password.length() < MIN_PASSWORD_LENGTH) {
            return "Password must be at least " + MIN_PASSWORD_LENGTH + " characters.";
        }
        if (!password.equals(repeatPassword)) {
            return "Passwords do not match.";
        }
        return null;
    }

    private static boolean isBlank(String value) {
        return value == null || value.isBlank();
    }
}
