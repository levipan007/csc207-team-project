package use_case.accounts.edit_truck;

/** Implemented by the edit truck presenter. */
public interface EditTruckOutputBoundary {
    void prepareSuccessView(EditTruckOutputData outputData);

    void prepareFailView(String errorMessage);
}
