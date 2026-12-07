package use_case.ordering.edit_order;

/** The operation exposed to the Edit order controller. */
public interface EditOrderInputBoundary {
    void execute(EditOrderInputData inputData);
}
