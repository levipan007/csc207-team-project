package use_case.analysis.weekly_earnings;

import entity.CompletedSale;
import java.time.Instant;
import java.util.List;

/** Data access needed by the weekly earnings use case. */
public interface WeeklyEarningsDataAccessInterface {
    /** Returns the truck's completed sales made at or after start and before end. */
    List<CompletedSale> getSalesData(String truckId, Instant start, Instant end);
}
