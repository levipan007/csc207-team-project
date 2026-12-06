package interface_adapter.accounts.edit_profile;

import interface_adapter.accounts.logged_in.LoggedInState;
import interface_adapter.accounts.logged_in.LoggedInViewModel;
import use_case.accounts.edit_profile.EditProfileOutputBoundary;
import use_case.accounts.edit_profile.EditProfileOutputData;

/** Shows the saved name and email on the Settings tab. */
public class EditProfilePresenter implements EditProfileOutputBoundary {
    private final LoggedInViewModel viewModel;

    public EditProfilePresenter(LoggedInViewModel viewModel) {
        this.viewModel = viewModel;
    }

    @Override
    public void prepareSuccessView(EditProfileOutputData outputData) {
        LoggedInState state = viewModel.getState();
        state.setDisplayName(outputData.getDisplayName());
        state.setEmail(outputData.getEmail());
        state.setMessage("Profile saved.");
        state.setChangedPart(LoggedInState.PROFILE);
        viewModel.notifyStateChanged();
    }

    @Override
    public void prepareFailView(String errorMessage) {
        viewModel.getState().setError(errorMessage);
        viewModel.notifyStateChanged();
    }
}
