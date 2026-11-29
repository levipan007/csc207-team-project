package data_access;

import use_case.menu_management.view_sales_summary.ViewSalesSummaryDataAccessInterface;

/**
 * Every use case's completed-sale storage needs. Ordering and analysis can add
 * their own data access interfaces to this list.
 */
public interface CompletedSalesDataAccess extends ViewSalesSummaryDataAccessInterface {
}
