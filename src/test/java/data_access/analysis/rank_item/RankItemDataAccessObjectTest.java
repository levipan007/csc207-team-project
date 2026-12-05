package data_access.analysis.rank_item;

import data_access.CompletedSalesDataAccess;
import entity.CompletedSale;
import entity.SaleLine;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Tests that the DAO returns exactly the sales from start (inclusive) to end (exclusive). */
class RankItemDataAccessObjectTest {
    private static final LocalDateTime START = LocalDateTime.of(2026, 11, 1, 0, 0);
    private static final LocalDateTime END = LocalDateTime.of(2026, 12, 1, 0, 0);

    @Test
    void keepsOnlySalesFromStartUpToButNotIncludingEnd() {
        List<CompletedSale> stored = List.of(
                saleAt("before-start", START.minusNanos(1)),
                saleAt("at-start", START),
                saleAt("middle", LocalDateTime.of(2026, 11, 15, 12, 30)),
                saleAt("just-before-end", END.minusNanos(1)),
                saleAt("at-end", END),
                saleAt("after-end", END.plusDays(3)));
        RankItemDataAccessObject dao = new RankItemDataAccessObject(truckId -> stored);

        List<CompletedSale> result = dao.getSalesData("truck-1", START, END);

        // Start counts, end doesn't, so back-to-back periods never count a sale twice.
        assertEquals(List.of("at-start", "middle", "just-before-end"), ids(result));
    }

    @Test
    void backToBackPeriodsSplitTheSalesWithoutOverlapOrGaps() {
        // The interactor asks for [previousStart, start) and then [start, now).
        // A sale exactly at the boundary must land in exactly one of them.
        LocalDateTime previousStart = START.minusMonths(1);
        List<CompletedSale> stored = List.of(
                saleAt("last-month", START.minusDays(10)),
                saleAt("boundary", START),
                saleAt("this-month", START.plusDays(10)));
        RankItemDataAccessObject dao = new RankItemDataAccessObject(truckId -> stored);

        List<CompletedSale> previous = dao.getSalesData("truck-1", previousStart, START);
        List<CompletedSale> current = dao.getSalesData("truck-1", START, END);

        assertEquals(List.of("last-month"), ids(previous));
        assertEquals(List.of("boundary", "this-month"), ids(current));
    }

    @Test
    void asksTheStoreForTheRequestedTruckOnly() {
        List<String> askedFor = new ArrayList<>();
        CompletedSalesDataAccess store = truckId -> {
            askedFor.add(truckId);
            return Collections.emptyList();
        };

        new RankItemDataAccessObject(store).getSalesData("truck-7", START, END);

        assertEquals(List.of("truck-7"), askedFor);
    }

    @Test
    void noStoredSalesGivesAnEmptyList() {
        RankItemDataAccessObject dao = new RankItemDataAccessObject(truckId -> Collections.emptyList());

        assertTrue(dao.getSalesData("truck-1", START, END).isEmpty());
    }

    /** A one-line sale completed at this local time, converted the same way the DAO converts. */
    private static CompletedSale saleAt(String id, LocalDateTime time) {
        Instant completedAt = time.atZone(ZoneId.systemDefault()).toInstant();
        return new CompletedSale(id, "truck-1", completedAt, List.of(new SaleLine("taco", "Taco", 500, 1)));
    }

    private static List<String> ids(List<CompletedSale> sales) {
        List<String> ids = new ArrayList<>();
        for (CompletedSale sale : sales) {
            ids.add(sale.getId());
        }
        return ids;
    }
}
