package use_case.accounts;

import entity.Truck;
import org.junit.jupiter.api.Test;
import use_case.accounts.edit_truck.EditTruckDataAccessInterface;
import use_case.accounts.edit_truck.EditTruckInputData;
import use_case.accounts.edit_truck.EditTruckInteractor;
import use_case.accounts.edit_truck.EditTruckOutputBoundary;
import use_case.accounts.edit_truck.EditTruckOutputData;
import use_case.shared.DataAccessException;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class EditTruckInteractorTest {
    private final FakeTrucks trucks = new FakeTrucks();
    private final RecordingPresenter presenter = new RecordingPresenter();
    private final EditTruckInteractor interactor = new EditTruckInteractor(trucks, presenter);

    @Test
    void savesNewNameAndCuisine() {
        interactor.execute(new EditTruckInputData("o1", "t1", " Taco Palace ", "Mexican"));

        assertNull(presenter.error);
        assertEquals("Taco Palace", presenter.success.getName());
        assertEquals("Mexican", presenter.success.getCuisine());
        assertEquals("Taco Palace", trucks.truck.getName());
        assertEquals("o1", trucks.truck.getOwnerId());
    }

    @Test
    void rejectsEmptyName() {
        interactor.execute(new EditTruckInputData("o1", "t1", " ", "Mexican"));
        assertEquals("Truck name is required.", presenter.error);
        assertEquals("Taco Time", trucks.truck.getName());
    }

    @Test
    void ownersCanOnlyEditTheirOwnTruck() {
        interactor.execute(new EditTruckInputData("o2", "t1", "Stolen Truck", ""));
        assertEquals("You can only edit your own truck.", presenter.error);
        assertEquals("Taco Time", trucks.truck.getName());
    }

    @Test
    void reportsMissingTruckAndStorageFailure() {
        interactor.execute(new EditTruckInputData("o1", "missing", "Taco Palace", ""));
        assertEquals("Could not find your truck.", presenter.error);
        interactor.execute(null);
        assertEquals("Log in to edit your truck.", presenter.error);
        trucks.broken = true;
        interactor.execute(new EditTruckInputData("o1", "t1", "Taco Palace", ""));
        assertEquals("Could not save your truck. Please try again.", presenter.error);
    }

    private static class FakeTrucks implements EditTruckDataAccessInterface {
        private Truck truck = new Truck("t1", "o1", "Taco Time", "");
        private boolean broken;

        @Override
        public Truck getTruck(String truckId) {
            return truck.getId().equals(truckId) ? truck : null;
        }

        @Override
        public void saveTruck(Truck newTruck) {
            if (broken) {
                throw new DataAccessException("disk full");
            }
            truck = newTruck;
        }
    }

    private static class RecordingPresenter implements EditTruckOutputBoundary {
        private EditTruckOutputData success;
        private String error;

        @Override
        public void prepareSuccessView(EditTruckOutputData outputData) {
            success = outputData;
            error = null;
        }

        @Override
        public void prepareFailView(String errorMessage) {
            error = errorMessage;
        }
    }
}
