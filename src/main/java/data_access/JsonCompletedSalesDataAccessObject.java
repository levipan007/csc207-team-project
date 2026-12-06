package data_access;

import entity.CompletedSale;
import entity.SaleLine;
import org.json.JSONArray;
import org.json.JSONObject;
import use_case.shared.DataAccessException;
import java.nio.file.Path;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

/** Reads completed-sales.json, and adds a sale each time an order is finished. */
public final class JsonCompletedSalesDataAccessObject implements CompletedSalesDataAccess {
    private final Path path;
    private final Object lock;

    public JsonCompletedSalesDataAccessObject(Path directory) {
        path = Objects.requireNonNull(directory).toAbsolutePath().normalize().resolve("completed-sales.json");
        lock = JsonFileStore.lockFor(path);
    }

    @Override
    public List<CompletedSale> findCompletedSales(String truckId) {
        synchronized (lock) {
            final List<CompletedSale> result = new ArrayList<>();
            for (CompletedSale sale : readAll()) {
                if (sale.getTruckId().equals(truckId)) {
                    result.add(sale);
                }
            }
            return result;
        }
    }

    @Override
    public void saveSale(CompletedSale sale) {
        Objects.requireNonNull(sale, "A completed sale is required.");
        synchronized (lock) {
            final List<CompletedSale> sales = readAll();
            boolean replaced = false;
            for (int index = 0; index < sales.size(); index++) {
                final CompletedSale existing = sales.get(index);
                if (existing.getId().equals(sale.getId())) {
                    if (!existing.getTruckId().equals(sale.getTruckId())) {
                        throw new DataAccessException("A sale ID cannot be moved to another truck.");
                    }
                    sales.set(index, sale);
                    replaced = true;
                }
            }
            if (!replaced) {
                sales.add(sale);
            }
            final JSONArray rows = new JSONArray();
            for (CompletedSale stored : sales) {
                rows.put(toJson(stored));
            }
            JsonFileStore.write(path, new JSONObject().put("schemaVersion", 1).put("completedSales", rows));
        }
    }

    private List<CompletedSale> readAll() {
        final JSONArray rows = JsonFileStore.read(path, "completedSales").getJSONArray("completedSales");
        final List<CompletedSale> result = new ArrayList<>();
        final Set<String> identifiers = new HashSet<>();
        try {
            for (int index = 0; index < rows.length(); index++) {
                final JSONObject row = rows.getJSONObject(index);
                final List<SaleLine> lines = new ArrayList<>();
                final JSONArray lineRows = row.getJSONArray("lines");
                for (int lineIndex = 0; lineIndex < lineRows.length(); lineIndex++) {
                    final JSONObject line = lineRows.getJSONObject(lineIndex);
                    lines.add(new SaleLine(JsonFileStore.string(line, "itemId"),
                            JsonFileStore.string(line, "nameAtPurchase"),
                            JsonFileStore.number(line, "unitPriceCents"),
                            Math.toIntExact(JsonFileStore.number(line, "quantity"))));
                }
                final CompletedSale sale = new CompletedSale(JsonFileStore.string(row, "id"),
                        JsonFileStore.string(row, "truckId"),
                        Instant.parse(JsonFileStore.string(row, "completedAt")), lines);
                if (!identifiers.add(sale.getId())) {
                    throw new IllegalArgumentException("Duplicate completed sale ID.");
                }
                result.add(sale);
            }
            return result;
        }
        catch (RuntimeException exception) {
            throw JsonFileStore.malformed(path, exception);
        }
    }

    private static JSONObject toJson(CompletedSale sale) {
        final JSONArray lines = new JSONArray();
        for (SaleLine line : sale.getLines()) {
            lines.put(new JSONObject().put("itemId", line.getItemId())
                    .put("nameAtPurchase", line.getNameAtPurchase())
                    .put("unitPriceCents", line.getUnitPriceCents()).put("quantity", line.getQuantity()));
        }
        return new JSONObject().put("id", sale.getId()).put("truckId", sale.getTruckId())
                .put("completedAt", sale.getCompletedAt().toString()).put("lines", lines);
    }
}
