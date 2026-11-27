package data_access;

import entity.MenuItem;
import org.json.JSONObject;
import org.junit.jupiter.api.Test;
import use_case.shared.DataAccessException;
import java.io.IOException;
import java.net.http.HttpRequest;
import java.util.List;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SupabaseMenuDataAccessObjectTest {
    private static final String ROW = "{\"id\":\"a\",\"truck_id\":\"truck-1\",\"name\":\"Taco\","
            + "\"description\":\"Spicy\",\"price_cents\":1250,\"image_reference\":\"\",\"available\":false,"
            + "\"archived\":true,\"category\":\"Mains\",\"prep_time_minutes\":7,"
            + "\"created_at\":\"2026-11-27T10:00:00+00:00\"}";

    @Test
    void getMapsRowAndSendsKeyHeadersAndEncodedFilter() {
        final FakeTransport transport = new FakeTransport().reply(200, "[" + ROW + "]");
        final MenuItem item = new SupabaseMenuDataAccessObject(FakeTransport.client(transport)).get("a b&c");
        assertEquals("Taco", item.getName());
        assertEquals(1250, item.getPriceCents());
        assertFalse(item.isAvailable());
        assertTrue(item.isArchived());
        assertEquals("Mains", item.getCategory());
        assertEquals(7, item.getPrepTimeMinutes());

        final HttpRequest request = transport.requests.get(0);
        assertEquals("GET", request.method());
        assertEquals("https://example.supabase.co/rest/v1/menu_items?id=eq.a%20b%26c", request.uri().toString());
        assertEquals("secret-anon-key", request.headers().firstValue("apikey").orElseThrow());
        assertEquals("Bearer secret-anon-key", request.headers().firstValue("Authorization").orElseThrow());
    }

    @Test
    void getReturnsNullWhenMissingAndListFiltersAndOrdersByTruck() {
        final FakeTransport transport = new FakeTransport().reply(200, "[]").reply(200, "[" + ROW + "]");
        final SupabaseMenuDataAccessObject dao = new SupabaseMenuDataAccessObject(FakeTransport.client(transport));
        assertNull(dao.get("missing"));
        final List<MenuItem> items = dao.getAllForTruck("truck-1");
        assertEquals(1, items.size());
        assertEquals("truck_id=eq.truck-1&order=created_at.asc,id.asc", transport.requests.get(1).uri().getQuery());
    }

    @Test
    void saveUpsertsSnakeCaseRow() {
        final FakeTransport transport = new FakeTransport().reply(200, "[]").reply(201, "");
        new SupabaseMenuDataAccessObject(FakeTransport.client(transport)).save(
                new MenuItem("a", "truck-1", "Taco", "Spicy", 1250, "taco.png", true, false, "Mains", 7));
        final HttpRequest upsert = transport.requests.get(1);
        assertEquals("POST", upsert.method());
        assertEquals("/rest/v1/menu_items", upsert.uri().getPath());
        assertEquals("resolution=merge-duplicates,return=minimal", upsert.headers().firstValue("Prefer").orElseThrow());
        final JSONObject body = new JSONObject(transport.bodies.get(1));
        assertEquals("truck-1", body.getString("truck_id"));
        assertEquals(1250, body.getLong("price_cents"));
        assertEquals("taco.png", body.getString("image_reference"));
        assertEquals(7, body.getInt("prep_time_minutes"));
        assertTrue(body.getBoolean("available"));
    }

    @Test
    void saveRefusesToMoveAnItemToAnotherTruck() {
        final FakeTransport transport = new FakeTransport().reply(200, "[" + ROW + "]");
        final SupabaseMenuDataAccessObject dao = new SupabaseMenuDataAccessObject(FakeTransport.client(transport));
        assertThrows(DataAccessException.class, () -> dao.save(
                new MenuItem("a", "truck-2", "Taco", "", 1250, "", true, false)));
        assertEquals(1, transport.requests.size());
    }

    @Test
    void httpErrorsAndOutagesBecomeDataAccessExceptionsWithoutTheKey() {
        final FakeTransport rejected = new FakeTransport().reply(401, "{\"message\":\"Invalid API key\"}");
        final DataAccessException error = assertThrows(DataAccessException.class,
                () -> new SupabaseMenuDataAccessObject(FakeTransport.client(rejected)).getAllForTruck("truck-1"));
        assertTrue(error.getMessage().contains("401"));
        assertFalse(error.getMessage().contains("secret-anon-key"));

        final FakeTransport offline = new FakeTransport().failWith(new IOException("no route"));
        assertThrows(DataAccessException.class,
                () -> new SupabaseMenuDataAccessObject(FakeTransport.client(offline)).get("a"));
    }

    @Test
    void malformedRowsBecomeDataAccessExceptions() {
        final FakeTransport transport = new FakeTransport().reply(200, "[{\"id\":\"a\"}]").reply(200, "not json");
        final SupabaseMenuDataAccessObject dao = new SupabaseMenuDataAccessObject(FakeTransport.client(transport));
        assertThrows(DataAccessException.class, () -> dao.get("a"));
        assertThrows(DataAccessException.class, () -> dao.get("a"));
    }
}
