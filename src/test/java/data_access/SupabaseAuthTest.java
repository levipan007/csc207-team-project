package data_access;

import org.json.JSONArray;
import org.junit.jupiter.api.Test;
import use_case.shared.DataAccessException;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SupabaseAuthTest {
    @Test
    void beforeLoggingInRequestsCarryOnlyTheAnonKey() {
        final FakeTransport transport = new FakeTransport().reply(200, "[]");
        FakeTransport.client(transport).select("menu_items", "truck_id=eq.t");
        assertEquals("Bearer secret-anon-key", transport.requests.get(0).headers().firstValue("Authorization").get());
    }

    @Test
    void anExpiredTokenIsRefreshedOnceAndTheRequestRetried() {
        final FakeTransport transport = new FakeTransport()
                .reply(200, "{\"access_token\":\"old\",\"refresh_token\":\"r1\"}")
                .reply(401, "{\"message\":\"JWT expired\"}")
                .reply(200, "{\"access_token\":\"new\",\"refresh_token\":\"r2\"}")
                .reply(200, "[{\"id\":\"x\"}]");
        final SupabaseClient client = FakeTransport.client(transport);
        assertTrue(client.signIn("sophie@trucktrack.app", "secret123"));

        final JSONArray rows = client.select("orders", "truck_id=eq.t");

        assertEquals(1, rows.length());
        assertTrue(transport.bodies.get(2).contains("\"refresh_token\":\"r1\""));
        assertEquals("Bearer new", transport.requests.get(3).headers().firstValue("Authorization").get());
    }

    @Test
    void aRefusedRefreshLogsOutAndReportsTheFailure() {
        final FakeTransport transport = new FakeTransport()
                .reply(200, "{\"access_token\":\"old\",\"refresh_token\":\"r1\"}")
                .reply(401, "{}").reply(400, "{\"error\":\"invalid_grant\"}");
        final SupabaseClient client = FakeTransport.client(transport);
        client.signIn("sophie@trucktrack.app", "secret123");
        assertThrows(DataAccessException.class, () -> client.select("orders", "truck_id=eq.t"));
        assertFalse(client.isSignedIn());
    }

    @Test
    void signUpRefusesWhenSupabaseWantsToConfirmTheEmail() {
        final FakeTransport transport = new FakeTransport().reply(200, "{\"id\":\"auth-1\",\"email\":\"a@b\"}");
        final DataAccessException error = assertThrows(DataAccessException.class,
                () -> FakeTransport.client(transport).signUp("sophie@trucktrack.app", "secret123"));
        assertTrue(error.getMessage().contains("Confirm email"), error.getMessage());
    }

    @Test
    void signingOutForgetsTheTokenEvenIfSupabaseIsUnreachable() {
        final FakeTransport transport = new FakeTransport().reply(200, "{\"access_token\":\"t\"}");
        final SupabaseClient client = FakeTransport.client(transport);
        client.signIn("sophie@trucktrack.app", "secret123");
        transport.failWith(new java.io.IOException("offline"));
        client.signOut();
        assertFalse(client.isSignedIn());
    }

    @Test
    void deletesNeedAFilter() {
        assertThrows(IllegalArgumentException.class,
                () -> FakeTransport.client(new FakeTransport()).delete("order_items", ""));
    }
}
