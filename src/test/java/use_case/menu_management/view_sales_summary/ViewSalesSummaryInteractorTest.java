package use_case.menu_management.view_sales_summary;

import entity.CompletedSale;
import entity.SaleLine;
import org.junit.jupiter.api.Test;
import use_case.shared.DataAccessException;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;

class ViewSalesSummaryInteractorTest {
    private static final LocalDate DAY = LocalDate.of(2026, 11, 20);

    @Test
    void emptySalesProduceAnExplicitSuccessfulZeroReport() {
        final RecordingPresenter presenter = new RecordingPresenter();
        new ViewSalesSummaryInteractor(truck -> Collections.emptyList(), presenter).execute(input(DAY, DAY));
        assertEquals(1, presenter.successCalls);
        assertNull(presenter.error);
        assertEquals(0, presenter.result.getTotalRevenueCents());
        assertEquals(0, presenter.result.getOrderCount());
        assertEquals(0, presenter.result.getItemCount());
        assertTrue(presenter.result.getTopItems().isEmpty());
    }

    @Test
    void reportUsesInclusiveTorontoDatesAndPurchasePricesAcrossRenames() {
        final List<CompletedSale> sales = Arrays.asList(
                sale("before", "truck-a", "2026-11-20T04:59:59Z", line("burger", "Old burger", 999, 9)),
                sale("start", "truck-a", "2026-11-20T05:00:00Z", line("burger", "Old burger", 1000, 2)),
                sale("end", "truck-a", "2026-11-21T04:59:59.999999999Z", line("burger", "New burger", 1250, 1),
                        line("fries", "Fries", 400, 4)),
                sale("after", "truck-a", "2026-11-21T05:00:00Z", line("burger", "New burger", 1250, 9)),
                sale("other", "truck-b", "2026-11-20T12:00:00Z", line("burger", "Other truck", 100, 30)));
        final RecordingPresenter presenter = new RecordingPresenter();
        new ViewSalesSummaryInteractor(truck -> sales, presenter).execute(input(DAY, DAY));
        assertEquals(1, presenter.successCalls);
        assertEquals(4850, presenter.result.getTotalRevenueCents());
        assertEquals(2, presenter.result.getOrderCount());
        assertEquals(7, presenter.result.getItemCount());
        final TopItemData first = presenter.result.getTopItems().get(0);
        assertEquals("fries", first.getItemId());
        assertEquals(4, first.getQuantity());
        final TopItemData second = presenter.result.getTopItems().get(1);
        assertEquals("New burger", second.getName());
        assertEquals(3250, second.getRevenueCents());
        assertThrows(UnsupportedOperationException.class, () -> presenter.result.getTopItems().clear());
    }

    @Test
    void timezoneIsConfigurableAndDaylightSavingOverlapCountsBothOrders() {
        final List<CompletedSale> sales = Arrays.asList(
                sale("one", "truck-a", "2026-11-01T05:30:00Z", line("one", "One", 100, 1)),
                sale("two", "truck-a", "2026-11-01T06:30:00Z", line("two", "Two", 200, 1)));
        final RecordingPresenter presenter = new RecordingPresenter();
        new ViewSalesSummaryInteractor(truck -> sales, presenter)
                .execute(input(LocalDate.of(2026, 11, 1), LocalDate.of(2026, 11, 1)));
        assertEquals(2, presenter.result.getOrderCount());
        assertEquals("two", presenter.result.getTopItems().get(0).getItemId());

        final RecordingPresenter utcPresenter = new RecordingPresenter();
        new ViewSalesSummaryInteractor(truck -> Collections.singletonList(
                sale("utc", "truck-a", "2026-11-20T01:00:00Z", line("one", "One", 100, 1))),
                utcPresenter, ZoneId.of("UTC")).execute(input(DAY, DAY));
        assertEquals(1, utcPresenter.result.getOrderCount());
    }

    @Test
    void springDaylightSavingReportIncludesTheWholeLocalDayAndExcludesAdjacentDays() {
        // Toronto changes from UTC-5 to UTC-4, so this local day lasts 23 hours.
        final LocalDate springChange = LocalDate.of(2026, 3, 8);
        final List<CompletedSale> sales = Arrays.asList(
                sale("before", "truck-a", "2026-03-08T04:59:59.999999999Z", line("burger", "Burger", 9000, 1)),
                sale("start", "truck-a", "2026-03-08T05:00:00Z", line("burger", "Burger", 100, 1)),
                sale("before-jump", "truck-a", "2026-03-08T06:59:59.999999999Z", line("burger", "Burger", 200, 1)),
                sale("after-jump", "truck-a", "2026-03-08T07:00:00Z", line("burger", "Burger", 300, 1)),
                sale("end", "truck-a", "2026-03-09T03:59:59.999999999Z", line("burger", "Burger", 400, 1)),
                sale("after", "truck-a", "2026-03-09T04:00:00Z", line("burger", "Burger", 9000, 1)));
        final RecordingPresenter presenter = new RecordingPresenter();
        new ViewSalesSummaryInteractor(truck -> sales, presenter).execute(input(springChange, springChange));

        assertEquals(1, presenter.successCalls);
        assertEquals(0, presenter.failureCalls);
        assertEquals(4, presenter.result.getOrderCount());
        assertEquals(4, presenter.result.getItemCount());
        assertEquals(1000, presenter.result.getTotalRevenueCents());
        assertEquals(1, presenter.result.getTopItems().size());
        assertEquals(4, presenter.result.getTopItems().get(0).getQuantity());
        assertEquals(1000, presenter.result.getTopItems().get(0).getRevenueCents());
    }

    @Test
    void itemsRankByUnitsThenRevenueThenItemId() {
        final RecordingPresenter presenter = new RecordingPresenter();
        new ViewSalesSummaryInteractor(truck -> Collections.singletonList(
                sale("sale", "truck-a", "2026-11-20T12:00:00Z",
                        line("z", "Z", 50, 2), line("high-revenue", "High revenue", 100, 2),
                        line("most-units", "Most units", 10, 3), line("a", "A", 50, 2))), presenter)
                .execute(input(DAY, DAY));
        assertEquals(1, presenter.successCalls);
        assertEquals(0, presenter.failureCalls);
        final List<TopItemData> topItems = presenter.result.getTopItems();
        assertEquals(4, topItems.size());
        assertEquals("most-units", topItems.get(0).getItemId());
        assertEquals("high-revenue", topItems.get(1).getItemId());
        assertEquals("a", topItems.get(2).getItemId());
        assertEquals("z", topItems.get(3).getItemId());
    }

    @Test
    void latestPurchaseNameUsesSaleIdToBreakTimeTiesRegardlessOfStorageOrder() {
        final CompletedSale older = sale("zzz", "truck-a", "2026-11-20T12:00:00Z",
                line("burger", "Old burger", 100, 1));
        final CompletedSale firstTie = sale("a", "truck-a", "2026-11-20T13:00:00Z",
                line("burger", "First tied name", 150, 1));
        final CompletedSale lastTie = sale("z", "truck-a", "2026-11-20T13:00:00Z",
                line("burger", "Last tied name", 200, 1));
        final List<List<CompletedSale>> storageOrders = Arrays.asList(
                Arrays.asList(lastTie, older, firstTie), Arrays.asList(firstTie, lastTie, older));
        for (List<CompletedSale> sales : storageOrders) {
            final RecordingPresenter presenter = new RecordingPresenter();
            new ViewSalesSummaryInteractor(truck -> sales, presenter).execute(input(DAY, DAY));
            assertEquals(1, presenter.successCalls);
            assertEquals(0, presenter.failureCalls);
            assertEquals(1, presenter.result.getTopItems().size());
            final TopItemData item = presenter.result.getTopItems().get(0);
            assertEquals("Last tied name", item.getName());
            assertEquals(3, item.getQuantity());
            assertEquals(450, item.getRevenueCents());
        }
    }

    @Test
    void invalidRequestsFailBeforeReadingStorage() {
        final List<ViewSalesSummaryInputData> invalid = Arrays.asList(null,
                new ViewSalesSummaryInputData(null, DAY, DAY),
                new ViewSalesSummaryInputData(" ", DAY, DAY), input(null, DAY), input(DAY, null),
                input(DAY.plusDays(1), DAY));
        for (ViewSalesSummaryInputData request : invalid) {
            final RecordingPresenter presenter = new RecordingPresenter();
            new ViewSalesSummaryInteractor(truck -> {
                fail("Invalid requests must not access storage.");
                return Collections.emptyList();
            }, presenter).execute(request);
            assertEquals(0, presenter.successCalls);
            assertEquals(1, presenter.failureCalls);
            assertNotNull(presenter.error);
        }
    }

    @Test
    void storageFailureDoesNotBecomeAnEmptySuccessfulReport() {
        final RecordingPresenter presenter = new RecordingPresenter();
        new ViewSalesSummaryInteractor(truck -> {
            throw new DataAccessException("Malformed completed-sales.json.");
        }, presenter).execute(input(DAY, DAY));
        assertEquals(0, presenter.successCalls);
        assertEquals(1, presenter.failureCalls);
        assertTrue(presenter.error.contains("Malformed"));
    }

    @Test
    void overflowingRevenueFailsInsteadOfWrappingNegative() {
        final RecordingPresenter presenter = new RecordingPresenter();
        new ViewSalesSummaryInteractor(truck -> Collections.singletonList(
                sale("sale", "truck-a", "2026-11-20T12:00:00Z",
                        line("a", "A", Long.MAX_VALUE, 1), line("b", "B", 1, 1))), presenter)
                .execute(input(DAY, DAY));
        assertEquals(1, presenter.failureCalls);
        assertEquals(0, presenter.successCalls);
        assertTrue(presenter.error.contains("too large"));
    }

    private static ViewSalesSummaryInputData input(LocalDate start, LocalDate end) {
        return new ViewSalesSummaryInputData("truck-a", start, end);
    }

    private static SaleLine line(String id, String name, long price, int quantity) {
        return new SaleLine(id, name, price, quantity);
    }

    private static CompletedSale sale(String id, String truck, String time, SaleLine... lines) {
        return new CompletedSale(id, truck, Instant.parse(time), Arrays.asList(lines));
    }

    private static final class RecordingPresenter implements ViewSalesSummaryOutputBoundary {
        private ViewSalesSummaryOutputData result;
        private String error;
        private int successCalls;
        private int failureCalls;

        @Override
        public void prepareSuccessView(ViewSalesSummaryOutputData outputData) {
            successCalls++;
            result = outputData;
        }

        @Override
        public void prepareFailView(String message) {
            failureCalls++;
            error = message;
        }
    }
}
