package use_case.ordering.finish_order;

import entity.CompletedSale;

/** Sales-history storage needed to record a finished order. */
public interface FinishOrderSalesDataAccessInterface {
    /**
     * Saves the sale, replacing any sale with the same ID, so finishing an order
     * again after a failed save never records it twice.
     */
    void saveSale(CompletedSale sale);
}
