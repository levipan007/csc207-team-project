package data_access;

import data_access.analysis.weekly_earnings.WeeklyEarningsDataAccessObject;
import entity.CompletedSale;
import interface_adapter.analysis.weekly_earnings.WeeklyEarningsPresenter;
import interface_adapter.analysis.weekly_earnings.WeeklyEarningsState;
import interface_adapter.analysis.weekly_earnings.WeeklyEarningsViewModel;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import org.junit.jupiter.api.Test;
import use_case.analysis.weekly_earnings.WeeklyEarningsInputData;
import use_case.analysis.weekly_earnings.WeeklyEarningsInteractor;
import use_case.shared.DataAccessException;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Weekly earnings on Supabase: the week is filtered in the query and every page is read. */
class WeeklyEarningsSupabasePagingTest {
    /** Thursday Dec 3, 2026, so "this week" is Mon Nov 30 to Sun Dec 6 (UTC). */
    private static final Clock CLOCK = Clock.fixed(Instant.parse("2026-12-03T12:00:00Z"), ZoneOffset.UTC);

    @Test
    void aSaleOnTheSecondPageStillCountsInTheWeeklyReport() {
        final FakeTransport transport = new FakeTransport()
                // This week, page 1: a $5 sale.
                .reply(200, "[" + sale("s1", "2026-12-01T18:00:00+00:00", 500) + "]")
                // This week, page 2: the $7 sale that a single request would have missed.
                .reply(200, "[" + sale("s2", "2026-12-02T18:00:00+00:00", 700) + "]")
                // This week, page 3: empty, so paging stops.
                .reply(200, "[]")
                // The week before: no sales.
                .reply(200, "[]");
        final WeeklyEarningsViewModel model = new WeeklyEarningsViewModel();
        final WeeklyEarningsInteractor interactor = new WeeklyEarningsInteractor(
                new WeeklyEarningsDataAccessObject(
                        new SupabaseCompletedSalesDataAccessObject(FakeTransport.client(transport))),
                new WeeklyEarningsPresenter(model), CLOCK);

        interactor.execute(new WeeklyEarningsInputData("truck-1", 0));

        final WeeklyEarningsState state = model.getState();
        assertFalse(state.isError());
        assertEquals("$12.00", state.getTotal());
        assertEquals("$7.00", state.getRows().get(2).getRevenue());
        assertEquals(4, transport.requests.size());
    }

    @Test
    void theQueryFiltersByDateAndAsksForEachPageFromWhereTheLastEnded() {
        final FakeTransport transport = new FakeTransport()
                .reply(200, "[" + sale("s1", "2026-12-01T18:00:00+00:00", 500) + ","
                        + sale("s2", "2026-12-02T18:00:00+00:00", 700) + "]")
                .reply(200, "[]");
        final SupabaseCompletedSalesDataAccessObject dao =
                new SupabaseCompletedSalesDataAccessObject(FakeTransport.client(transport));

        final List<CompletedSale> sales = dao.findCompletedSales("truck-1",
                Instant.parse("2026-11-30T00:00:00Z"), Instant.parse("2026-12-07T00:00:00Z"));

        assertEquals(2, sales.size());
        final String first = transport.requests.get(0).uri().getRawQuery();
        assertTrue(first.contains("truck_id=eq.truck-1"), first);
        assertTrue(first.contains("completed_at=gte.2026-11-30T00%3A00%3A00Z"), first);
        assertTrue(first.contains("completed_at=lt.2026-12-07T00%3A00%3A00Z"), first);
        assertTrue(first.endsWith("&offset=0"), first);
        // The second page starts after the two rows already read.
        assertTrue(transport.requests.get(1).uri().getRawQuery().endsWith("&offset=2"));
    }

    @Test
    void aMalformedSaleInAPageBecomesADataAccessException() {
        final FakeTransport transport = new FakeTransport()
                .reply(200, "[{\"id\":\"s1\",\"truck_id\":\"truck-1\",\"completed_at\":\"yesterday\","
                        + "\"sale_lines\":[]}]");
        final SupabaseCompletedSalesDataAccessObject dao =
                new SupabaseCompletedSalesDataAccessObject(FakeTransport.client(transport));

        assertThrows(DataAccessException.class,
                () -> dao.findCompletedSales("truck-1",
                        Instant.parse("2026-11-30T00:00:00Z"), Instant.parse("2026-12-07T00:00:00Z")));
    }

    /** One Supabase completed_sales row with a single sale line worth the given cents. */
    private static String sale(String id, String completedAt, long cents) {
        return "{\"id\":\"" + id + "\",\"truck_id\":\"truck-1\",\"completed_at\":\"" + completedAt + "\","
                + "\"sale_lines\":[{\"sale_id\":\"" + id + "\",\"line_no\":1,\"item_id\":\"taco\","
                + "\"name_at_purchase\":\"Taco\",\"unit_price_cents\":" + cents + ",\"quantity\":1}]}";
    }
}
