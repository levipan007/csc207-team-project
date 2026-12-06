package interface_adapter.accounts.edit_profile;

import interface_adapter.session.CurrentSession;
import use_case.accounts.edit_profile.EditProfileInputBoundary;
import use_case.accounts.edit_profile.EditProfileInputData;

/** Sends the new name and email, for the owner in the current session. */
public class EditProfileController {
    private final EditProfileInputBoundary interactor;
    private final CurrentSession session;

    public EditProfileController(EditProfileInputBoundary interactor, CurrentSession session) {
        this.interactor = interactor;
        this.session = session;
    }

    public void execute(String displayName, String email) {
        interactor.execute(new EditProfileInputData(session.getOwnerId(), displayName, email));
    }
}
