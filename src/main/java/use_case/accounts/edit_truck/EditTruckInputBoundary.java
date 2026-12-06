package use_case.accounts.edit_truck;

/** Called by the edit truck controller. */
public interface EditTruckInputBoundary {
    void execute(EditTruckInputData inputData);
}
