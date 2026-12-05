package interface_adapter.accounts.edit_truck;

import interface_adapter.session.CurrentSession;
import use_case.accounts.edit_truck.EditTruckInputBoundary;
import use_case.accounts.edit_truck.EditTruckInputData;

/** Sends the new truck name and cuisine, for the truck in the current session. */
public class EditTruckController {
    private final EditTruckInputBoundary interactor;
    private final CurrentSession session;

    public EditTruckController(EditTruckInputBoundary interactor, CurrentSession session) {
        this.interactor = interactor;
        this.session = session;
    }

    public void execute(String name, String cuisine) {
        interactor.execute(new EditTruckInputData(session.getOwnerId(), session.getTruckId(), name, cuisine));
    }
}
