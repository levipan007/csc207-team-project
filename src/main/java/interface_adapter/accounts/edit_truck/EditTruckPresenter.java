package interface_adapter.accounts.edit_truck;

import interface_adapter.accounts.logged_in.LoggedInState;
import interface_adapter.accounts.logged_in.LoggedInViewModel;
import use_case.accounts.edit_truck.EditTruckOutputBoundary;
import use_case.accounts.edit_truck.EditTruckOutputData;

/** Shows the saved truck name and cuisine on the Settings tab. */
public class EditTruckPresenter implements EditTruckOutputBoundary {
    private final LoggedInViewModel viewModel;

    public EditTruckPresenter(LoggedInViewModel viewModel) {
        this.viewModel = viewModel;
    }

    @Override
    public void prepareSuccessView(EditTruckOutputData outputData) {
        LoggedInState state = viewModel.getState();
        state.setTruckName(outputData.getName());
        state.setCuisine(outputData.getCuisine());
        state.setMessage("Truck saved.");
        state.setChangedPart(LoggedInState.TRUCK);
        viewModel.notifyStateChanged();
    }

    @Override
    public void prepareFailView(String errorMessage) {
        viewModel.getState().setError(errorMessage);
        viewModel.notifyStateChanged();
    }
}
