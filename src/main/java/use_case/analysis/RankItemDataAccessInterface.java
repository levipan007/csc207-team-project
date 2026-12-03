package use_case.analysis;

import entity.CompletedSale;
import java.time.LocalDateTime;
import java.util.List;

/** Data access needed by the rank items use case. */
public interface RankItemDataAccessInterface {
    /** Returns the truck's completed sales made at or after start and before end. */
    List<CompletedSale> getSalesData(String truckId, LocalDateTime start, LocalDateTime end);
}
