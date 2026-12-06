package use_case.accounts.edit_truck;

import entity.Truck;
import use_case.shared.DataAccessException;

/** Changes the name and cuisine of the logged-in owner's truck. */
public class EditTruckInteractor implements EditTruckInputBoundary {
    private final EditTruckDataAccessInterface dataAccess;
    private final EditTruckOutputBoundary presenter;

    public EditTruckInteractor(EditTruckDataAccessInterface dataAccess, EditTruckOutputBoundary presenter) {
        this.dataAccess = dataAccess;
        this.presenter = presenter;
    }

    @Override
    public void execute(EditTruckInputData input) {
        if (input == null || input.getOwnerId() == null || input.getTruckId() == null) {
            presenter.prepareFailView("Log in to edit your truck.");
            return;
        }
        if (input.getName() == null || input.getName().isBlank()) {
            presenter.prepareFailView("Truck name is required.");
            return;
        }
        Truck updated;
        try {
            Truck truck = dataAccess.getTruck(input.getTruckId());
            if (truck == null) {
                presenter.prepareFailView("Could not find your truck.");
                return;
            }
            // An owner can only change their own truck.
            if (!truck.getOwnerId().equals(input.getOwnerId())) {
                presenter.prepareFailView("You can only edit your own truck.");
                return;
            }
            updated = truck.withDetails(input.getName(), input.getCuisine());
            dataAccess.saveTruck(updated);
        }
        catch (IllegalArgumentException exception) {
            presenter.prepareFailView(exception.getMessage());
            return;
        }
        catch (DataAccessException exception) {
            presenter.prepareFailView("Could not save your truck. Please try again.");
            return;
        }
        presenter.prepareSuccessView(new EditTruckOutputData(updated.getName(), updated.getCuisine()));
    }
}
