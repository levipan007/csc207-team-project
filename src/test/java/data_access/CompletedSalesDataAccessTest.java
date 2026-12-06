package data_access;

import entity.CompletedSale;
import entity.SaleLine;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests the default weekly earnings range on the shared sales store (what JSON storage uses):
 * exactly the sales from start (inclusive) to end (exclusive).
 */
class CompletedSalesDataAccessTest {
    private static final Instant START = Instant.parse("2026-11-30T05:00:00Z");
    private static final Instant END = Instant.parse("2026-12-07T05:00:00Z");

    @Test
    void keepsOnlySalesFromStartUpToButNotIncludingEnd() {
        List<CompletedSale> stored = List.of(
                saleAt("before-start", START.minusNanos(1)),
                saleAt("at-start", START),
                saleAt("middle", Instant.parse("2026-12-03T17:00:00Z")),
                saleAt("just-before-end", END.minusNanos(1)),
                saleAt("at-end", END),
                saleAt("after-end", END.plusSeconds(3600)));
        CompletedSalesDataAccess store = truckId -> stored;

        List<CompletedSale> result = store.getSalesData("truck-1", START, END);

        // Start counts, end doesn't, so this week and last week never share a sale.
        assertEquals(List.of("at-start", "middle", "just-before-end"), ids(result));
    }

    @Test
    void asksTheStoreForTheRequestedTruckOnly() {
        List<String> askedFor = new ArrayList<>();
        CompletedSalesDataAccess store = truckId -> {
            askedFor.add(truckId);
            return Collections.emptyList();
        };

        List<CompletedSale> result = store.getSalesData("truck-7", START, END);

        assertEquals(List.of("truck-7"), askedFor);
        assertTrue(result.isEmpty());
    }

    private static CompletedSale saleAt(String id, Instant completedAt) {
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
