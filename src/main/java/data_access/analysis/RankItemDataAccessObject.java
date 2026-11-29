package data_access.analysis;

import data_access.CompletedSalesDataAccess;
import entity.CompletedSale;
import use_case.analysis.RankItemDataAccessInterface;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;

/** Data access for the rank items use case. */
public final class RankItemDataAccessObject implements RankItemDataAccessInterface {
    private final CompletedSalesDataAccess salesDataAccess;

    public RankItemDataAccessObject(CompletedSalesDataAccess salesDataAccess) {
        this.salesDataAccess = salesDataAccess;
    }

    @Override
    public List<CompletedSale> getSalesData(String truckId, LocalDateTime start) {
        List<CompletedSale> allSales = salesDataAccess.findCompletedSales(truckId);
        // Convert the time to Instant, the format sales store completedAt in, so they can be compared for filtering.
        Instant startInstant =start.atZone(ZoneId.systemDefault()).toInstant();
        List<CompletedSale> filteredSales = new ArrayList<>();
        // Filter: keep only the sales completed at or after the start time.
        for (CompletedSale sale : allSales) {
            if (!sale.getCompletedAt().isBefore(startInstant)) {
                filteredSales.add(sale);
            }
        }
        return filteredSales;
    }
}
