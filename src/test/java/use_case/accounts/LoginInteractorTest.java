package use_case.accounts;

import entity.Owner;
import entity.Truck;
import org.junit.jupiter.api.Test;
import use_case.accounts.login.LoginDataAccessInterface;
import use_case.accounts.login.LoginInputData;
import use_case.accounts.login.LoginInteractor;
import use_case.accounts.login.LoginOutputBoundary;
import use_case.accounts.login.LoginOutputData;
import use_case.shared.DataAccessException;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class LoginInteractorTest {
    private final FakeAccounts accounts = new FakeAccounts();
    private final RecordingPresenter presenter = new RecordingPresenter();
    private final LoginInteractor interactor = new LoginInteractor(accounts,
            new SignUpInteractorTest.FakeHasher(), presenter);

    @Test
    void logsInWithTheRightPassword() {
        interactor.execute(new LoginInputData(" Talha ", "secret123"));

        assertNull(presenter.error);
        assertEquals("o1", presenter.success.getOwnerId());
        assertEquals("t1", presenter.success.getTruckId());
        assertEquals("talha", presenter.success.getUsername());
        assertEquals("Talha", presenter.success.getDisplayName());
        assertEquals("Taco Time", presenter.success.getTruckName());
    }

    @Test
    void wrongPasswordAndUnknownUserGiveTheSameMessage() {
        interactor.execute(new LoginInputData("talha", "wrongpass"));
        assertEquals("Wrong username or password.", presenter.error);
        interactor.execute(new LoginInputData("nobody", "secret123"));
        assertEquals("Wrong username or password.", presenter.error);
        assertNull(presenter.success);
    }

    @Test
    void asksForBothFields() {
        interactor.execute(new LoginInputData("", "secret123"));
        assertEquals("Enter your username and password.", presenter.error);
        interactor.execute(new LoginInputData("talha", ""));
        assertEquals("Enter your username and password.", presenter.error);
        interactor.execute(null);
        assertEquals("Enter your username and password.", presenter.error);
    }

    @Test
    void reportsStorageFailure() {
        accounts.broken = true;
        interactor.execute(new LoginInputData("talha", "secret123"));
        assertEquals("Could not load the accounts. Please try again.", presenter.error);
    }

    @Test
    void switchToSignUpGoesStraightToThePresenter() {
        interactor.switchToSignUpView();
        assertTrue(presenter.switchedToSignUp);
    }

    private static class FakeAccounts implements LoginDataAccessInterface {
        private final Owner owner = new Owner("o1", "talha", "hashed:secret123", "Talha", "", "t1");
        private final Truck truck = new Truck("t1", "o1", "Taco Time", "Mexican");
        private boolean broken;

        @Override
        public Owner getByUsername(String username) {
            if (broken) {
                throw new DataAccessException("cannot read");
            }
            return owner.getUsername().equals(username) ? owner : null;
        }

        @Override
        public Truck getTruck(String truckId) {
            return truck.getId().equals(truckId) ? truck : null;
        }
    }

    private static class RecordingPresenter implements LoginOutputBoundary {
        private LoginOutputData success;
        private String error;
        private boolean switchedToSignUp;

        @Override
        public void switchToSignUpView() {
            switchedToSignUp = true;
        }

        @Override
        public void prepareSuccessView(LoginOutputData outputData) {
            success = outputData;
            error = null;
        }

        @Override
        public void prepareFailView(String errorMessage) {
            error = errorMessage;
        }
    }
}
