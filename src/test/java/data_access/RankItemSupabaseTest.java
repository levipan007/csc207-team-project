package data_access;

import data_access.analysis.rank_item.RankItemDataAccessObject;
import interface_adapter.analysis.rank_item.RankItemPresenter;
import interface_adapter.analysis.rank_item.RankItemState;
import interface_adapter.analysis.rank_item.RankItemViewModel;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.junit.jupiter.api.Test;
import use_case.analysis.rank_item.RankItemInputData;
import use_case.analysis.rank_item.RankItemInteractor;
import use_case.analysis.rank_item.SortByUnits;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

/** Rank items on Supabase with a long sales history: recent sales must not be cut off. */
class RankItemSupabaseTest {
    /** Supabase's default cap on rows per reply. */
    private static final int MAX_ROWS = 1000;

    @Test
    void aRecentSaleIsRankedEvenWithAThousandOlderSales() {
        // 1,000 old fries sales (a year ago) and one taco sale an hour ago.
        final Instant now = Instant.now();
        final List<Row> stored = new ArrayList<>();
        for (int index = 0; index < MAX_ROWS; index++) {
            stored.add(new Row(String.format("old-%04d", index), now.minus(Duration.ofDays(365)).plusSeconds(index),
                    "fries", "Fries"));
        }
        stored.add(new Row("recent-taco", now.minus(Duration.ofHours(1)), "taco", "Taco"));
        final RankItemViewModel model = new RankItemViewModel();
        final RankItemInteractor interactor = new RankItemInteractor(
                new RankItemDataAccessObject(new SupabaseCompletedSalesDataAccessObject(
                        new SupabaseClient(new SupabaseConfig("https://example.supabase.co/", "key"),
                                request -> fakeSupabase(stored, request.uri().getRawQuery())))),
                new RankItemPresenter(model));

        interactor.execute(new RankItemInputData("truck-1", "P1D", new SortByUnits()));

        final RankItemState state = model.getState();
        assertFalse(state.isError());
        assertEquals(1, state.getRows().size());
        assertEquals("Taco", state.getRows().get(0).getItemName());
    }

    /**
     * Answers a completed_sales query the way Supabase would: applies the completed_at range if
     * the query has one, keeps the oldest-first order, then returns at most MAX_ROWS from offset.
     */
    private static SupabaseClient.Response fakeSupabase(List<Row> stored, String query) {
        final Instant from = instantAfter(query, "completed_at=gte.");
        final Instant to = instantAfter(query, "completed_at=lt.");
        final int offset = intAfter(query, "offset=", 0);
        final List<Row> matching = new ArrayList<>();
        for (Row row : stored) {
            if ((from == null || !row.completedAt.isBefore(from)) && (to == null || row.completedAt.isBefore(to))) {
                matching.add(row);
            }
        }
        final StringBuilder body = new StringBuilder("[");
        for (int index = offset; index < Math.min(matching.size(), offset + MAX_ROWS); index++) {
            if (body.length() > 1) {
                body.append(',');
            }
            body.append(matching.get(index).json());
        }
        return new SupabaseClient.Response(200, body.append(']').toString());
    }

    private static Instant instantAfter(String query, String key) {
        final Matcher match = Pattern.compile(Pattern.quote(key) + "([^&]+)").matcher(query);
        return match.find() ? Instant.parse(URLDecoder.decode(match.group(1), StandardCharsets.UTF_8)) : null;
    }

    private static int intAfter(String query, String key, int fallback) {
        final Matcher match = Pattern.compile("(?:^|&)" + Pattern.quote(key) + "(\\d+)").matcher(query);
        return match.find() ? Integer.parseInt(match.group(1)) : fallback;
    }

    /** One stored sale of a single item, as a Supabase completed_sales row. */
    private static final class Row {
        private final String id;
        private final Instant completedAt;
        private final String itemId;
        private final String name;

        Row(String id, Instant completedAt, String itemId, String name) {
            this.id = id;
            this.completedAt = completedAt;
            this.itemId = itemId;
            this.name = name;
        }

        String json() {
            return "{\"id\":\"" + id + "\",\"truck_id\":\"truck-1\",\"completed_at\":\"" + completedAt + "\","
                    + "\"sale_lines\":[{\"sale_id\":\"" + id + "\",\"line_no\":1,\"item_id\":\"" + itemId + "\","
                    + "\"name_at_purchase\":\"" + name + "\",\"unit_price_cents\":500,\"quantity\":1}]}";
        }
    }
}
