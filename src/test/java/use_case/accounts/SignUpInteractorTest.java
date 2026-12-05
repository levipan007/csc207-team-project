package use_case.accounts;

import entity.Owner;
import entity.Truck;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import use_case.accounts.sign_up.SignUpDataAccessInterface;
import use_case.accounts.sign_up.SignUpInputData;
import use_case.accounts.sign_up.SignUpInteractor;
import use_case.accounts.sign_up.SignUpOutputBoundary;
import use_case.accounts.sign_up.SignUpOutputData;
import use_case.shared.DataAccessException;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SignUpInteractorTest {
    private final FakeAccounts accounts = new FakeAccounts();
    private final RecordingPresenter presenter = new RecordingPresenter();
    private int nextId = 1;
    private final SignUpInteractor interactor = new SignUpInteractor(accounts, new FakeHasher(), presenter,
            () -> "id" + nextId++);

    @Test
    void savesOwnerAndTruckWithHashedPassword() {
        interactor.execute(input(" Talha ", "secret123", "secret123", "Talha", "talha@mail.com",
                "Taco Time", "Mexican"));

        assertNull(presenter.error);
        assertEquals("talha", presenter.success.getUsername());
        assertEquals("Taco Time", presenter.success.getTruckName());
        assertEquals(1, accounts.owners.size());
        Owner owner = accounts.owners.get(0);
        Truck truck = accounts.trucks.get(0);
        assertEquals("talha", owner.getUsername());
        assertEquals("hashed:secret123", owner.getPasswordHash());
        assertNotEquals("secret123", owner.getPasswordHash());
        assertEquals(truck.getId(), owner.getTruckId());
        assertEquals(owner.getId(), truck.getOwnerId());
        assertEquals("Mexican", truck.getCuisine());
    }

    @Test
    void rejectsTakenUsernameIgnoringCase() {
        interactor.execute(input("talha", "secret123", "secret123", "Talha", "", "Taco Time", ""));
        interactor.execute(input("TALHA", "another12", "another12", "Other", "", "Burger Bus", ""));

        assertEquals("Username \"talha\" is already taken.", presenter.error);
        assertEquals(1, accounts.owners.size());
    }

    @Test
    void rejectsShortPassword() {
        interactor.execute(input("talha", "short", "short", "Talha", "", "Taco Time", ""));
        assertEquals("Password must be at least 8 characters.", presenter.error);
        assertTrue(accounts.owners.isEmpty());
    }

    @Test
    void rejectsPasswordsThatDoNotMatch() {
        interactor.execute(input("talha", "secret123", "secret124", "Talha", "", "Taco Time", ""));
        assertEquals("Passwords do not match.", presenter.error);
    }

    @Test
    void rejectsMissingFields() {
        interactor.execute(input(" ", "secret123", "secret123", "Talha", "", "Taco Time", ""));
        assertEquals("Username is required.", presenter.error);
        interactor.execute(input("talha", "", "", "Talha", "", "Taco Time", ""));
        assertEquals("Password is required.", presenter.error);
        interactor.execute(input("talha", "secret123", "secret123", "", "", "Taco Time", ""));
        assertEquals("Your name is required.", presenter.error);
        interactor.execute(input("talha", "secret123", "secret123", "Talha", "", "  ", ""));
        assertEquals("Truck name is required.", presenter.error);
        interactor.execute(null);
        assertEquals("Sign up details are required.", presenter.error);
        assertTrue(accounts.owners.isEmpty());
    }

    @Test
    void passesOnEntityRulesForUsernameAndEmail() {
        interactor.execute(input("ab", "secret123", "secret123", "Talha", "", "Taco Time", ""));
        assertEquals("Username must be at least 3 characters with no spaces.", presenter.error);
        interactor.execute(input("talha", "secret123", "secret123", "Talha", "not-an-email", "Taco Time", ""));
        assertEquals("Email is not valid.", presenter.error);
        assertTrue(accounts.owners.isEmpty());
    }

    @Test
    void reportsStorageFailure() {
        accounts.failOnSave = true;
        interactor.execute(input("talha", "secret123", "secret123", "Talha", "", "Taco Time", ""));
        assertEquals("Could not save the account. Please try again.", presenter.error);
        assertNull(presenter.success);
    }

    @Test
    void switchToLoginGoesStraightToThePresenter() {
        interactor.switchToLoginView();
        assertTrue(presenter.switchedToLogin);
    }

    private static SignUpInputData input(String username, String password, String repeat, String name,
                                         String email, String truckName, String cuisine) {
        return new SignUpInputData(username, password, repeat, name, email, truckName, cuisine);
    }

    /** Pretend hasher so the test can check that the raw password is not stored. */
    static class FakeHasher implements PasswordHasher {
        @Override
        public String hash(String rawPassword) {
            return "hashed:" + rawPassword;
        }

        @Override
        public boolean matches(String rawPassword, String storedHash) {
            return storedHash.equals(hash(rawPassword));
        }
    }

    private static class FakeAccounts implements SignUpDataAccessInterface {
        private final List<Owner> owners = new ArrayList<>();
        private final List<Truck> trucks = new ArrayList<>();
        private boolean failOnSave;

        @Override
        public boolean existsByUsername(String username) {
            for (Owner owner : owners) {
                if (owner.getUsername().equals(username)) {
                    return true;
                }
            }
            return false;
        }

        @Override
        public void save(Owner owner, Truck truck) {
            if (failOnSave) {
                throw new DataAccessException("disk full");
            }
            owners.add(owner);
            trucks.add(truck);
        }
    }

    private static class RecordingPresenter implements SignUpOutputBoundary {
        private SignUpOutputData success;
        private String error;
        private boolean switchedToLogin;

        @Override
        public void switchToLoginView() {
            switchedToLogin = true;
        }

        @Override
        public void prepareSuccessView(SignUpOutputData outputData) {
            success = outputData;
            error = null;
        }

        @Override
        public void prepareFailView(String errorMessage) {
            error = errorMessage;
        }
    }
}
