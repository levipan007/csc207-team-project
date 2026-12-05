package use_case.accounts.edit_profile;

import entity.Owner;
import use_case.shared.DataAccessException;

/** Changes the logged-in owner's name and email. The username and password stay the same. */
public class EditProfileInteractor implements EditProfileInputBoundary {
    private final EditProfileDataAccessInterface dataAccess;
    private final EditProfileOutputBoundary presenter;

    public EditProfileInteractor(EditProfileDataAccessInterface dataAccess, EditProfileOutputBoundary presenter) {
        this.dataAccess = dataAccess;
        this.presenter = presenter;
    }

    @Override
    public void execute(EditProfileInputData input) {
        if (input == null || input.getOwnerId() == null) {
            presenter.prepareFailView("Log in to edit your profile.");
            return;
        }
        if (input.getDisplayName() == null || input.getDisplayName().isBlank()) {
            presenter.prepareFailView("Your name is required.");
            return;
        }
        Owner updated;
        try {
            Owner owner = dataAccess.getOwner(input.getOwnerId());
            if (owner == null) {
                presenter.prepareFailView("Could not find your account.");
                return;
            }
            // Owner checks the email, so the rule lives in one place.
            updated = owner.withProfile(input.getDisplayName(), input.getEmail());
            dataAccess.saveOwner(updated);
        }
        catch (IllegalArgumentException exception) {
            presenter.prepareFailView(exception.getMessage());
            return;
        }
        catch (DataAccessException exception) {
            presenter.prepareFailView("Could not save your profile. Please try again.");
            return;
        }
        presenter.prepareSuccessView(new EditProfileOutputData(updated.getDisplayName(), updated.getEmail()));
    }
}
