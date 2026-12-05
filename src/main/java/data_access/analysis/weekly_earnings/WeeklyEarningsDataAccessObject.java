package data_access.analysis.weekly_earnings;

import data_access.CompletedSalesDataAccess;
import entity.CompletedSale;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import use_case.analysis.weekly_earnings.WeeklyEarningsDataAccessInterface;

/** Data access for the weekly earnings use case: the shared sales store, filtered to one time range. */
public final class WeeklyEarningsDataAccessObject implements WeeklyEarningsDataAccessInterface {
    private final CompletedSalesDataAccess salesDataAccess;

    public WeeklyEarningsDataAccessObject(CompletedSalesDataAccess salesDataAccess) {
        this.salesDataAccess = salesDataAccess;
    }

    @Override
    public List<CompletedSale> getSalesData(String truckId, Instant start, Instant end) {
        List<CompletedSale> filteredSales = new ArrayList<>();
        // Keep only the sales completed at or after start and before end.
        for (CompletedSale sale : salesDataAccess.findCompletedSales(truckId)) {
            Instant completedAt = sale.getCompletedAt();
            if (!completedAt.isBefore(start) && completedAt.isBefore(end)) {
                filteredSales.add(sale);
            }
        }
        return filteredSales;
    }
}
