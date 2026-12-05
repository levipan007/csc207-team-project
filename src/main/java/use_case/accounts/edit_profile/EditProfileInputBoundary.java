package use_case.accounts.edit_profile;

/** Called by the edit profile controller. */
public interface EditProfileInputBoundary {
    void execute(EditProfileInputData inputData);
}
