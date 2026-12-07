package data_access;

import entity.CompletedSale;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import use_case.analysis.weekly_earnings.WeeklyEarningsDataAccessInterface;
import use_case.menu_management.view_sales_summary.ViewSalesSummaryDataAccessInterface;
import use_case.ordering.finish_order.FinishOrderSalesDataAccessInterface;

/**
 * Every use case's completed-sale storage needs. Ordering and analysis can add
 * their own data access interfaces to this list.
 */
public interface CompletedSalesDataAccess extends ViewSalesSummaryDataAccessInterface,
        WeeklyEarningsDataAccessInterface, FinishOrderSalesDataAccessInterface {

    /**
     * Weekly earnings: the truck's sales completed at or after start and before end. By default
     * this loads every sale and filters here, which is fine for a local file. A remote store
     * should override it to filter in the query, so it never has to download (or page past) old sales.
     */
    @Override
    default List<CompletedSale> getSalesData(String truckId, Instant start, Instant end) {
        final List<CompletedSale> inRange = new ArrayList<>();
        for (CompletedSale sale : findCompletedSales(truckId)) {
            final Instant completedAt = sale.getCompletedAt();
            if (!completedAt.isBefore(start) && completedAt.isBefore(end)) {
                inRange.add(sale);
            }
        }
        return inRange;
    }

    /**
     * Finish order: records a sale. The JSON and Supabase stores override this. The default
     * only exists so a test can still write a read-only store as a lambda.
     */
    @Override
    default void saveSale(CompletedSale sale) {
        throw new UnsupportedOperationException("This sales store is read-only.");
    }
}
