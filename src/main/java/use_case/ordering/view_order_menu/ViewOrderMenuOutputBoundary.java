package use_case.ordering.view_order_menu;

/** Results delivered to the View order menu presenter. */
public interface ViewOrderMenuOutputBoundary {
    void prepareSuccessView(ViewOrderMenuOutputData outputData);

    void prepareFailView(String message);
}
