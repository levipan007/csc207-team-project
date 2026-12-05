package use_case.accounts;

import entity.Owner;
import org.junit.jupiter.api.Test;
import use_case.accounts.edit_profile.EditProfileDataAccessInterface;
import use_case.accounts.edit_profile.EditProfileInputData;
import use_case.accounts.edit_profile.EditProfileInteractor;
import use_case.accounts.edit_profile.EditProfileOutputBoundary;
import use_case.accounts.edit_profile.EditProfileOutputData;
import use_case.shared.DataAccessException;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class EditProfileInteractorTest {
    private final FakeOwners owners = new FakeOwners();
    private final RecordingPresenter presenter = new RecordingPresenter();
    private final EditProfileInteractor interactor = new EditProfileInteractor(owners, presenter);

    @Test
    void savesNewNameAndEmailAndKeepsTheRest() {
        interactor.execute(new EditProfileInputData("o1", " Talha Efe ", "talha@mail.com"));

        assertNull(presenter.error);
        assertEquals("Talha Efe", presenter.success.getDisplayName());
        assertEquals("talha@mail.com", presenter.success.getEmail());
        assertEquals("Talha Efe", owners.owner.getDisplayName());
        assertEquals("talha", owners.owner.getUsername());
        assertEquals("hash", owners.owner.getPasswordHash());
        assertEquals("t1", owners.owner.getTruckId());
    }

    @Test
    void rejectsEmptyNameAndBadEmail() {
        interactor.execute(new EditProfileInputData("o1", "  ", ""));
        assertEquals("Your name is required.", presenter.error);
        interactor.execute(new EditProfileInputData("o1", "Talha", "not-an-email"));
        assertEquals("Email is not valid.", presenter.error);
        assertEquals("Talha", owners.owner.getDisplayName());
        assertEquals(0, owners.saves);
    }

    @Test
    void reportsMissingAccountAndStorageFailure() {
        interactor.execute(new EditProfileInputData("someone-else", "Talha", ""));
        assertEquals("Could not find your account.", presenter.error);
        interactor.execute(null);
        assertEquals("Log in to edit your profile.", presenter.error);
        owners.broken = true;
        interactor.execute(new EditProfileInputData("o1", "Talha", ""));
        assertEquals("Could not save your profile. Please try again.", presenter.error);
    }

    private static class FakeOwners implements EditProfileDataAccessInterface {
        private Owner owner = new Owner("o1", "talha", "hash", "Talha", "", "t1");
        private int saves;
        private boolean broken;

        @Override
        public Owner getOwner(String ownerId) {
            return owner.getId().equals(ownerId) ? owner : null;
        }

        @Override
        public void saveOwner(Owner newOwner) {
            if (broken) {
                throw new DataAccessException("disk full");
            }
            owner = newOwner;
            saves++;
        }
    }

    private static class RecordingPresenter implements EditProfileOutputBoundary {
        private EditProfileOutputData success;
        private String error;

        @Override
        public void prepareSuccessView(EditProfileOutputData outputData) {
            success = outputData;
            error = null;
        }

        @Override
        public void prepareFailView(String errorMessage) {
            error = errorMessage;
        }
    }
}
