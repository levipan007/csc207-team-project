package use_case.ordering.view_open_orders;

/** The operation exposed to the View open orders controller. */
public interface ViewOpenOrdersInputBoundary {
    void execute(ViewOpenOrdersInputData inputData);
}
