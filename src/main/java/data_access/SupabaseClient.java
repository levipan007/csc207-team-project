package data_access;

import org.json.JSONArray;
import org.json.JSONObject;
import org.json.JSONTokener;
import use_case.shared.DataAccessException;
import java.io.IOException;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.Objects;

/** A small client for Supabase's REST API (PostgREST), shared by the Supabase data access objects. */
public final class SupabaseClient {
    private static final Duration TIMEOUT = Duration.ofSeconds(15);

    /** Sends one request; replaced by a fake in tests so they never touch the network. */
    interface Transport {
        Response send(HttpRequest request) throws IOException, InterruptedException;
    }

    /** The parts of an HTTP response the client needs. */
    static final class Response {
        private final int status;
        private final String body;

        Response(int status, String body) {
            this.status = status;
            this.body = body == null ? "" : body;
        }

        int status() {
            return status;
        }

        String body() {
            return body;
        }
    }

    private final SupabaseConfig config;
    private final Transport transport;

    public SupabaseClient(SupabaseConfig config) {
        this(config, httpTransport());
    }

    SupabaseClient(SupabaseConfig config, Transport transport) {
        this.config = Objects.requireNonNull(config, "A Supabase config is required.");
        this.transport = Objects.requireNonNull(transport);
    }

    /** GET rows from a table; {@code query} is a PostgREST query string such as {@code id=eq.abc}. */
    JSONArray select(String table, String query) {
        final HttpRequest request = base(table, query).GET().build();
        final String body = send(request, table);
        try {
            final JSONTokener tokens = new JSONTokener(body);
            final JSONArray rows = new JSONArray(tokens);
            if (tokens.nextClean() != 0) {
                throw new IllegalArgumentException("Trailing content.");
            }
            return rows;
        }
        catch (RuntimeException exception) {
            throw new DataAccessException("Supabase returned an unreadable reply for " + table + ".", exception);
        }
    }

    /** Insert the row, or update it when its primary key already exists. */
    void upsert(String table, JSONObject row) {
        final HttpRequest request = base(table, "")
                .header("Content-Type", "application/json")
                .header("Prefer", "resolution=merge-duplicates,return=minimal")
                .POST(HttpRequest.BodyPublishers.ofString(row.toString(), StandardCharsets.UTF_8))
                .build();
        send(request, table);
    }

    /** Inserts a new ID atomically, leaving any existing row unchanged. */
    void insertIfAbsent(String table, JSONObject row) {
        final HttpRequest request = base(table, "on_conflict=id")
                .header("Content-Type", "application/json")
                .header("Prefer", "resolution=ignore-duplicates,return=minimal")
                .POST(HttpRequest.BodyPublishers.ofString(row.toString(), StandardCharsets.UTF_8))
                .build();
        send(request, table);
    }

    /** Deletes the rows matching a PostgREST filter such as {@code order_id=eq.abc&line_no=gt.2}. */
    void delete(String table, String query) {
        if (query == null || query.isEmpty()) {
            throw new IllegalArgumentException("A delete needs a filter, so it can never empty a table.");
        }
        final HttpRequest request = base(table, query)
                .header("Prefer", "return=minimal")
                .DELETE()
                .build();
        send(request, table);
    }

    /** A PostgREST filter value for a timestamp, URL-encoded: {@code gte.<instant>} and so on. */
    static String time(String operator, Instant instant) {
        return operator + "." + URLEncoder.encode(instant.toString(), StandardCharsets.UTF_8);
    }

    /** A PostgREST equality filter value, URL-encoded: {@code eq.<value>}. */
    static String eq(String value) {
        return "eq." + URLEncoder.encode(Objects.requireNonNull(value), StandardCharsets.UTF_8).replace("+", "%20");
    }

    private HttpRequest.Builder base(String table, String query) {
        final String suffix = query.isEmpty() ? "" : "?" + query;
        return HttpRequest.newBuilder(URI.create(config.getUrl() + "/rest/v1/" + table + suffix))
                .timeout(TIMEOUT)
                .header("apikey", config.getAnonKey())
                .header("Authorization", "Bearer " + config.getAnonKey())
                .header("Accept", "application/json");
    }

    private String send(HttpRequest request, String table) {
        final Response response;
        try {
            response = transport.send(request);
        }
        catch (IOException exception) {
            throw new DataAccessException("Could not confirm the Supabase request; check your connection.",
                    exception);
        }
        catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            throw new DataAccessException("The Supabase request was interrupted.", exception);
        }
        if (response.status() < 200 || response.status() >= 300) {
            // The reply body goes in the cause, for debugging; it never contains the key.
            throw new DataAccessException("Supabase rejected the " + table + " request (HTTP "
                    + response.status() + ").", new IllegalStateException(response.body()));
        }
        return response.body();
    }

    private static Transport httpTransport() {
        final HttpClient client = HttpClient.newBuilder().connectTimeout(TIMEOUT).build();
        return request -> {
            final HttpResponse<String> response = client.send(request,
                    HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
            return new Response(response.statusCode(), response.body());
        };
    }
}
