package use_case.accounts.edit_profile;

/** Implemented by the edit profile presenter. */
public interface EditProfileOutputBoundary {
    void prepareSuccessView(EditProfileOutputData outputData);

    void prepareFailView(String errorMessage);
}
