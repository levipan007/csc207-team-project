package data_access.analysis.weekly_earnings;

import data_access.CompletedSalesDataAccess;
import entity.CompletedSale;
import java.time.Instant;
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
        // Ask the store for this range only, so the date filter happens in the query (Supabase)
        // rather than after loading every sale, which could miss sales past the first page.
        return salesDataAccess.findCompletedSales(truckId, start, end);
    }
}
