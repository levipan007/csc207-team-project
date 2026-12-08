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

/**
 * A small client for Supabase's REST API (PostgREST) and Auth, shared by the
 * Supabase data access objects. Before anyone logs in, requests carry only the
 * anon key, which the database's row-level security allows almost nothing. After
 * {@link #signIn}, requests carry that owner's access token, so the database only
 * shows and accepts their own truck's rows. The token is refreshed automatically
 * when it expires, so a long shift never logs the owner out.
 */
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
    private final Object sessionLock = new Object();
    private volatile String accessToken;
    private volatile String refreshToken;

    public SupabaseClient(SupabaseConfig config) {
        this(config, httpTransport());
    }

    SupabaseClient(SupabaseConfig config, Transport transport) {
        this.config = Objects.requireNonNull(config, "A Supabase config is required.");
        this.transport = Objects.requireNonNull(transport);
    }

    /**
     * Creates a Supabase Auth user and logs them in.
     *
     * @return the new user's ID, or null when the email is already registered
     * @throws DataAccessException when Supabase asks for email confirmation, which this
     *     app can't do (turn off "Confirm email" under Authentication in the dashboard)
     */
    String signUp(String email, String password) {
        final HttpRequest request = authRequest("signup", new JSONObject().put("email", email)
                .put("password", password));
        final Response response = exchange(request, "sign up");
        if (response.status() == 400 || response.status() == 422) {
            final String body = response.body().toLowerCase();
            if (body.contains("already") || body.contains("exists")) {
                return null;
            }
        }
        final JSONObject reply = ok(response, "sign up");
        if (!reply.has("access_token")) {
            throw new DataAccessException("Supabase wants to confirm the email first. Turn off \"Confirm email\" "
                    + "under Authentication > Sign In / Providers in the Supabase dashboard.");
        }
        keepSession(reply);
        return reply.getJSONObject("user").getString("id");
    }

    /** Logs in with email and password; false when they're wrong. */
    boolean signIn(String email, String password) {
        final HttpRequest request = authRequest("token?grant_type=password", new JSONObject().put("email", email)
                .put("password", password));
        final Response response = exchange(request, "log in");
        if (response.status() == 400 || response.status() == 401) {
            return false;
        }
        keepSession(ok(response, "log in"));
        return true;
    }

    /** Forgets the logged-in owner, and tells Supabase to end the session (best effort). */
    void signOut() {
        final String token = accessToken;
        clearSession();
        if (token != null) {
            try {
                transport.send(HttpRequest.newBuilder(URI.create(config.getUrl() + "/auth/v1/logout"))
                        .timeout(TIMEOUT).header("apikey", config.getAnonKey())
                        .header("Authorization", "Bearer " + token)
                        .POST(HttpRequest.BodyPublishers.noBody()).build());
            }
            catch (IOException exception) {
                // Already forgotten locally; the token expires on its own.
            }
            catch (InterruptedException exception) {
                Thread.currentThread().interrupt();
            }
        }
    }

    /** True while an owner is logged in through Supabase Auth. */
    boolean isSignedIn() {
        return accessToken != null;
    }

    /** Calls a database function, e.g. {@code rpc/username_taken}, and returns its JSON reply. */
    String rpc(String function, JSONObject arguments) {
        return send(() -> base("rpc/" + function, "")
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(arguments.toString(), StandardCharsets.UTF_8))
                .build(), function);
    }

    /** GET rows from a table; {@code query} is a PostgREST query string such as {@code id=eq.abc}. */
    JSONArray select(String table, String query) {
        final String body = send(() -> base(table, query).GET().build(), table);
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
        send(() -> base(table, "")
                .header("Content-Type", "application/json")
                .header("Prefer", "resolution=merge-duplicates,return=minimal")
                .POST(HttpRequest.BodyPublishers.ofString(row.toString(), StandardCharsets.UTF_8))
                .build(), table);
    }

    /** Inserts a new ID atomically, leaving any existing row unchanged. */
    void insertIfAbsent(String table, JSONObject row) {
        send(() -> base(table, "on_conflict=id")
                .header("Content-Type", "application/json")
                .header("Prefer", "resolution=ignore-duplicates,return=minimal")
                .POST(HttpRequest.BodyPublishers.ofString(row.toString(), StandardCharsets.UTF_8))
                .build(), table);
    }

    /** Deletes the rows matching a PostgREST filter such as {@code order_id=eq.abc&line_no=gt.2}. */
    void delete(String table, String query) {
        if (query == null || query.isEmpty()) {
            throw new IllegalArgumentException("A delete needs a filter, so it can never empty a table.");
        }
        send(() -> base(table, query).header("Prefer", "return=minimal").DELETE().build(), table);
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
                .header("Authorization", "Bearer " + (accessToken != null ? accessToken : config.getAnonKey()))
                .header("Accept", "application/json");
    }

    private HttpRequest authRequest(String path, JSONObject body) {
        return HttpRequest.newBuilder(URI.create(config.getUrl() + "/auth/v1/" + path))
                .timeout(TIMEOUT)
                .header("apikey", config.getAnonKey())
                .header("Content-Type", "application/json")
                .header("Accept", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(body.toString(), StandardCharsets.UTF_8))
                .build();
    }

    private void keepSession(JSONObject reply) {
        synchronized (sessionLock) {
            accessToken = reply.getString("access_token");
            refreshToken = reply.optString("refresh_token", null);
        }
    }

    private void clearSession() {
        synchronized (sessionLock) {
            accessToken = null;
            refreshToken = null;
        }
    }

    /** Swaps an expired access token for a new one; false if there's nothing to refresh with. */
    private boolean refresh(String expiredToken) {
        synchronized (sessionLock) {
            if (accessToken != null && !accessToken.equals(expiredToken)) {
                return true;  // Another request already refreshed it.
            }
            if (refreshToken == null) {
                return false;
            }
            final Response response = exchange(authRequest("token?grant_type=refresh_token",
                    new JSONObject().put("refresh_token", refreshToken)), "session refresh");
            if (response.status() < 200 || response.status() >= 300) {
                clearSession();
                return false;
            }
            keepSession(ok(response, "session refresh"));
            return true;
        }
    }

    private JSONObject ok(Response response, String what) {
        if (response.status() < 200 || response.status() >= 300) {
            throw new DataAccessException("Supabase rejected the " + what + " (HTTP " + response.status() + ").",
                    new IllegalStateException(response.body()));
        }
        try {
            return new JSONObject(response.body());
        }
        catch (RuntimeException exception) {
            throw new DataAccessException("Supabase returned an unreadable " + what + " reply.", exception);
        }
    }

    private Response exchange(HttpRequest request, String what) {
        try {
            return transport.send(request);
        }
        catch (IOException exception) {
            throw new DataAccessException("Could not confirm the Supabase " + what + "; check your connection.",
                    exception);
        }
        catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            throw new DataAccessException("The Supabase request was interrupted.", exception);
        }
    }

    /** Builds a request fresh for each try, so a retry after a token refresh carries the new token. */
    private interface RequestFactory {
        HttpRequest build();
    }

    private String send(RequestFactory factory, String table) {
        final String tokenUsed = accessToken;
        Response response = exchange(factory.build(), "request");
        if (response.status() == 401 && tokenUsed != null && refresh(tokenUsed)) {
            response = exchange(factory.build(), "request");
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
