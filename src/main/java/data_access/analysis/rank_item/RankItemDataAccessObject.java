package data_access.analysis.rank_item;

import data_access.CompletedSalesDataAccess;
import entity.CompletedSale;
import use_case.analysis.rank_item.RankItemDataAccessInterface;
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
    public List<CompletedSale> getSalesData(String truckId, LocalDateTime start, LocalDateTime end) {
        List<CompletedSale> allSales = salesDataAccess.findCompletedSales(truckId);
        // Convert the times to Instant, the format sales store completedAt in, so they can be compared for filtering.
        Instant startInstant =start.atZone(ZoneId.systemDefault()).toInstant();
        Instant endInstant = end.atZone(ZoneId.systemDefault()).toInstant();
        List<CompletedSale> filteredSales = new ArrayList<>();
        // Filter: keep only the sales completed at or after start and before end,
        for (CompletedSale sale : allSales) {
            Instant completedAt = sale.getCompletedAt();
            if (!completedAt.isBefore(startInstant) && completedAt.isBefore(endInstant)) {
                filteredSales.add(sale);
            }
        }
        return filteredSales;
    }
}
