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
}
