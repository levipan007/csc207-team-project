package use_case.ordering.edit_order;

/** Results delivered to the Edit order presenter. */
public interface EditOrderOutputBoundary {
    void prepareSuccessView(EditOrderOutputData outputData);

    void prepareFailView(String message);
}
