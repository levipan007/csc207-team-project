package data_access;

import entity.CompletedSale;
import entity.SaleLine;
import org.json.JSONArray;
import org.json.JSONObject;
import use_case.shared.DataAccessException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.TreeMap;

/** Reads and writes the Supabase {@code completed_sales} table, with each sale's {@code sale_lines}. */
public final class SupabaseCompletedSalesDataAccessObject implements CompletedSalesDataAccess {
    /** Rows asked for per request. Supabase may send fewer; paging continues until an empty page. */
    private static final int PAGE_SIZE = 1000;

    private final SupabaseClient client;

    public SupabaseCompletedSalesDataAccessObject(SupabaseClient client) {
        this.client = Objects.requireNonNull(client, "A Supabase client is required.");
    }

    @Override
    public List<CompletedSale> findCompletedSales(String truckId) {
        // select=*,sale_lines(*) embeds each sale's lines through the foreign key.
        final JSONArray rows = client.select("completed_sales", "truck_id=" + SupabaseClient.eq(truckId)
                + "&select=*,sale_lines(*)&order=completed_at.asc,id.asc");
        final List<CompletedSale> result = new ArrayList<>();
        try {
            for (int index = 0; index < rows.length(); index++) {
                result.add(fromRow(rows.getJSONObject(index)));
            }
        }
        catch (RuntimeException exception) {
            throw new DataAccessException("Supabase returned a malformed completed sale.", exception);
        }
        return result;
    }

    /**
     * Asks Supabase only for sales in [start, end), and keeps asking for the next page until
     * one comes back empty. Supabase caps how many rows one reply holds, so a single request
     * could silently miss the newest sales.
     */
    @Override
    public List<CompletedSale> getSalesData(String truckId, Instant start, Instant end) {
        final String query = "truck_id=" + SupabaseClient.eq(truckId)
                + "&completed_at=gte." + encode(start) + "&completed_at=lt." + encode(end)
                + "&select=*,sale_lines(*)&order=completed_at.asc,id.asc&limit=" + PAGE_SIZE;
        final List<CompletedSale> result = new ArrayList<>();
        while (true) {
            final JSONArray rows = client.select("completed_sales", query + "&offset=" + result.size());
            if (rows.length() == 0) {
                return result;
            }
            try {
                for (int index = 0; index < rows.length(); index++) {
                    result.add(fromRow(rows.getJSONObject(index)));
                }
            }
            catch (RuntimeException exception) {
                throw new DataAccessException("Supabase returned a malformed completed sale.", exception);
            }
        }
    }

    private static String encode(Instant instant) {
        return URLEncoder.encode(instant.toString(), StandardCharsets.UTF_8);
    }

    /**
     * Upserts the sale, then each line by (sale, line number), so saving the same
     * sale again replaces it. Line numbers start at 1, in the sale's line order.
     */
    @Override
    public void saveSale(CompletedSale sale) {
        Objects.requireNonNull(sale, "A completed sale is required.");
        // A sale has its order's ID, so order_id links the two for the dashboard views.
        client.upsert("completed_sales", new JSONObject().put("id", sale.getId())
                .put("truck_id", sale.getTruckId()).put("order_id", sale.getId())
                .put("completed_at", sale.getCompletedAt().toString()));
        final List<SaleLine> lines = sale.getLines();
        for (int index = 0; index < lines.size(); index++) {
            final SaleLine line = lines.get(index);
            client.upsert("sale_lines", new JSONObject().put("sale_id", sale.getId()).put("line_no", index + 1)
                    .put("item_id", line.getItemId()).put("name_at_purchase", line.getNameAtPurchase())
                    .put("unit_price_cents", line.getUnitPriceCents()).put("quantity", line.getQuantity()));
        }
    }

    private static CompletedSale fromRow(JSONObject row) {
        final JSONArray lineRows = row.getJSONArray("sale_lines");
        final TreeMap<Long, SaleLine> lines = new TreeMap<>();
        for (int index = 0; index < lineRows.length(); index++) {
            final JSONObject line = lineRows.getJSONObject(index);
            final SaleLine saleLine = new SaleLine(JsonFileStore.string(line, "item_id"),
                    JsonFileStore.string(line, "name_at_purchase"),
                    JsonFileStore.number(line, "unit_price_cents"),
                    Math.toIntExact(JsonFileStore.number(line, "quantity")));
            if (lines.put(JsonFileStore.number(line, "line_no"), saleLine) != null) {
                throw new IllegalArgumentException("Duplicate sale line number.");
            }
        }
        // Postgres returns timestamptz with an offset, e.g. 2026-11-19T12:00:00+00:00.
        final Instant completedAt = OffsetDateTime.parse(JsonFileStore.string(row, "completed_at")).toInstant();
        return new CompletedSale(JsonFileStore.string(row, "id"), JsonFileStore.string(row, "truck_id"),
                completedAt, new ArrayList<>(lines.values()));
    }
}
