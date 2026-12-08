package data_access;

import entity.CompletedSale;
import org.junit.jupiter.api.Test;
import use_case.shared.DataAccessException;
import java.time.Instant;
import java.util.List;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SupabaseCompletedSalesDataAccessObjectTest {
    @Test
    void readsEmbeddedLinesInLineOrderAndFiltersByTruck() {
        final FakeTransport transport = new FakeTransport().reply(200, "[{\"id\":\"s1\",\"truck_id\":\"truck-1\","
                + "\"completed_at\":\"2026-11-19T12:30:00.123+00:00\",\"sale_lines\":["
                + "{\"sale_id\":\"s1\",\"line_no\":2,\"item_id\":\"b\",\"name_at_purchase\":\"Fries\","
                + "\"unit_price_cents\":400,\"quantity\":1},"
                + "{\"sale_id\":\"s1\",\"line_no\":1,\"item_id\":\"a\",\"name_at_purchase\":\"Taco\","
                + "\"unit_price_cents\":1250,\"quantity\":2}]}]");
        final List<CompletedSale> sales = new SupabaseCompletedSalesDataAccessObject(
                FakeTransport.client(transport)).findCompletedSales("truck-1");
        assertEquals(1, sales.size());
        final CompletedSale sale = sales.get(0);
        assertEquals(Instant.parse("2026-11-19T12:30:00.123Z"), sale.getCompletedAt());
        assertEquals("Taco", sale.getLines().get(0).getNameAtPurchase());
        assertEquals("Fries", sale.getLines().get(1).getNameAtPurchase());
        final String query = transport.requests.get(0).uri().getQuery();
        assertTrue(query.startsWith("truck_id=eq.truck-1&select=*,sale_lines(*)"), query);
    }

    @Test
    void emptyTableMeansNoSales() {
        final FakeTransport transport = new FakeTransport().reply(200, "[]");
        assertTrue(new SupabaseCompletedSalesDataAccessObject(FakeTransport.client(transport))
                .findCompletedSales("truck-1").isEmpty());
    }

    @Test
    void malformedSalesBecomeDataAccessExceptions() {
        final FakeTransport transport = new FakeTransport()
                .reply(200, "[{\"id\":\"s1\",\"truck_id\":\"truck-1\",\"completed_at\":\"yesterday\","
                        + "\"sale_lines\":[]}]")
                .reply(200, "[{\"id\":\"s1\",\"truck_id\":\"truck-1\"}]");
        final SupabaseCompletedSalesDataAccessObject dao =
                new SupabaseCompletedSalesDataAccessObject(FakeTransport.client(transport));
        assertThrows(DataAccessException.class, () -> dao.findCompletedSales("truck-1"));
        assertThrows(DataAccessException.class, () -> dao.findCompletedSales("truck-1"));
    }

    @Test
    void savingASaleUpsertsItAndEachNumberedLine() {
        final FakeTransport transport = new FakeTransport().reply(201, "").reply(201, "").reply(201, "");
        new SupabaseCompletedSalesDataAccessObject(FakeTransport.client(transport)).saveSale(new CompletedSale(
                "o1", "truck-1", Instant.parse("2026-12-06T18:15:00Z"), List.of(
                        new entity.SaleLine("burger", "Burger", 1250, 2),
                        new entity.SaleLine("pop", "Pop", 250, 1))));

        assertEquals(3, transport.requests.size());
        assertTrue(transport.requests.get(0).uri().getPath().endsWith("/completed_sales"));
        assertTrue(transport.bodies.get(0).contains("\"truck_id\":\"truck-1\""), transport.bodies.get(0));
        assertTrue(transport.bodies.get(0).contains("\"order_id\":\"o1\""), "the sale links to its order");
        assertTrue(transport.requests.get(1).uri().getPath().endsWith("/sale_lines"));
        assertTrue(transport.bodies.get(1).contains("\"line_no\":1"), transport.bodies.get(1));
        assertTrue(transport.bodies.get(2).contains("\"line_no\":2"), transport.bodies.get(2));
        assertTrue(transport.requests.get(0).headers().firstValue("Prefer").orElse("")
                .contains("merge-duplicates"));
    }
}
