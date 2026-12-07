package data_access.analysis.rank_item;

import data_access.CompletedSalesDataAccess;
import entity.CompletedSale;
import use_case.analysis.rank_item.RankItemDataAccessInterface;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;

/** Data access for the rank items use case. */
public final class RankItemDataAccessObject implements RankItemDataAccessInterface {
    private final CompletedSalesDataAccess salesDataAccess;

    public RankItemDataAccessObject(CompletedSalesDataAccess salesDataAccess) {
        this.salesDataAccess = salesDataAccess;
    }

    @Override
    public List<CompletedSale> getSalesData(String truckId, LocalDateTime start, LocalDateTime end) {
        // Convert the times to Instant, the format sales store completedAt in.
        Instant startInstant = start.atZone(ZoneId.systemDefault()).toInstant();
        Instant endInstant = end.atZone(ZoneId.systemDefault()).toInstant();
        // Ask the store for this range only. Supabase filters in the query and reads every page;
        // loading all sales first could stop at the first page of old sales and miss recent ones.
        return salesDataAccess.getSalesData(truckId, startInstant, endInstant);
    }
}
