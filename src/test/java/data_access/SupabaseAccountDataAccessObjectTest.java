package data_access;

import entity.Owner;
import entity.Truck;
import org.junit.jupiter.api.Test;
import security.Pbkdf2PasswordHasher;
import use_case.shared.DataAccessException;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SupabaseAccountDataAccessObjectTest {
    private static final String SESSION = "{\"access_token\":\"user-token\",\"refresh_token\":\"r1\","
            + "\"user\":{\"id\":\"auth-1\"}}";
    private static final String OWNER_ROW = "[{\"id\":\"owner-1\",\"username\":\"sophie\","
            + "\"display_name\":\"Sophie\",\"email\":\"\",\"truck_id\":\"truck-1\"}]";

    @Test
    void usernamesBecomeStandInEmails() {
        assertEquals("sophie@trucktrack.app", SupabaseAccountDataAccessObject.authEmail(" Sophie "));
        assertEquals("taco_truck.1@trucktrack.app", SupabaseAccountDataAccessObject.authEmail("taco_truck.1"));
        assertEquals("u-6a6fc3a9@trucktrack.app", SupabaseAccountDataAccessObject.authEmail("joé"));
    }

    @Test
    void theUsernameCheckAsksTheDatabaseFunction() {
        final FakeTransport transport = new FakeTransport().reply(200, "true").reply(200, "false");
        final SupabaseAccountDataAccessObject dao = dao(transport);
        assertTrue(dao.existsByUsername("Sophie"));
        assertFalse(dao.existsByUsername("nobody"));
        assertTrue(transport.requests.get(0).uri().getPath().endsWith("/rest/v1/rpc/username_taken"));
        assertEquals("{\"p_username\":\"sophie\"}", transport.bodies.get(0));
    }

    @Test
    void signUpCreatesTheLoginThenSavesRowsAsThatOwnerWithNoPassword() {
        final FakeTransport transport = new FakeTransport().reply(200, SESSION).reply(201, "").reply(201, "")
                .reply(204, "");
        dao(transport).save(new Owner("owner-1", "Sophie", "pbkdf2$hash", "Sophie", "", "truck-1"),
                new Truck("truck-1", "owner-1", "Waifu Truck", "Snacks"), "secret123");

        assertTrue(transport.requests.get(0).uri().getPath().endsWith("/auth/v1/signup"));
        assertTrue(transport.bodies.get(0).contains("\"email\":\"sophie@trucktrack.app\""));
        assertTrue(transport.requests.get(1).uri().getPath().endsWith("/owners"));
        assertEquals("Bearer user-token", transport.requests.get(1).headers().firstValue("Authorization").get(),
                "rows are saved as the new owner, so row security allows them");
        assertFalse(transport.bodies.get(1).contains("password"), transport.bodies.get(1));
        assertFalse(transport.bodies.get(1).contains("pbkdf2"), "no hash leaves the app");
        assertTrue(transport.requests.get(2).uri().getPath().endsWith("/trucks"));
        assertTrue(transport.requests.get(3).uri().getPath().endsWith("/auth/v1/logout"),
                "sign up ends on the login screen, logged out");
    }

    @Test
    void aSignUpThatFailedHalfWayCanBeFinishedWithTheSamePassword() {
        final FakeTransport transport = new FakeTransport()
                .reply(422, "{\"code\":\"user_already_exists\"}").reply(200, SESSION)
                .reply(201, "").reply(201, "").reply(204, "");
        dao(transport).save(new Owner("owner-1", "sophie", "h", "Sophie", "", "truck-1"),
                new Truck("truck-1", "owner-1", "Waifu Truck", ""), "secret123");
        assertTrue(transport.requests.get(1).uri().getQuery().contains("grant_type=password"));
        assertTrue(transport.requests.get(2).uri().getPath().endsWith("/owners"));
    }

    @Test
    void someoneElsesUsernameIsRefused() {
        final FakeTransport transport = new FakeTransport()
                .reply(422, "{\"code\":\"user_already_exists\"}").reply(400, "{\"error\":\"invalid_grant\"}");
        final DataAccessException error = assertThrows(DataAccessException.class, () -> dao(transport).save(
                new Owner("owner-2", "sophie", "h", "Someone", "", "truck-2"),
                new Truck("truck-2", "owner-2", "Other", ""), "not-their-password"));
        assertEquals("That username is already taken.", error.getMessage());
        assertEquals(2, transport.requests.size(), "nothing is written");
    }

    @Test
    void loggingInChecksThePasswordWithSupabaseAndLoadsOnlyThatOwner() {
        final FakeTransport transport = new FakeTransport().reply(200, SESSION).reply(200, OWNER_ROW)
                .reply(400, "{\"error\":\"invalid_grant\"}");
        final SupabaseAccountDataAccessObject dao = dao(transport);

        final Owner owner = dao.authenticate("Sophie", "secret123", new Pbkdf2PasswordHasher());
        assertEquals("owner-1", owner.getId());
        assertEquals("Bearer user-token", transport.requests.get(1).headers().firstValue("Authorization").get());
        assertFalse(new Pbkdf2PasswordHasher().matches("secret123", owner.getPasswordHash()),
                "the placeholder hash never matches a password");

        assertNull(dao.authenticate("sophie", "wrong", new Pbkdf2PasswordHasher()));
    }

    @Test
    void anOwnerOnlySavesTheirOwnRowsWithoutAHash() {
        final FakeTransport transport = new FakeTransport().reply(201, "").reply(201, "");
        final SupabaseAccountDataAccessObject dao = dao(transport);
        dao.saveOwner(new Owner("owner-1", "sophie", "h", "Sophie S", "s@mail.com", "truck-1"));
        dao.saveTruck(new Truck("truck-1", "owner-1", "Taco Palace", "Mexican"));
        assertTrue(transport.bodies.get(0).contains("\"display_name\":\"Sophie S\""));
        assertFalse(transport.bodies.get(0).contains("password"));
        assertTrue(transport.bodies.get(1).contains("\"name\":\"Taco Palace\""));
    }

    @Test
    void readsTrucksAndReportsMissingOnes() {
        final FakeTransport transport = new FakeTransport()
                .reply(200, "[{\"id\":\"truck-1\",\"owner_id\":\"owner-1\",\"name\":\"Waifu Truck\",\"cuisine\":\"\"}]")
                .reply(200, "[]");
        final SupabaseAccountDataAccessObject dao = dao(transport);
        assertEquals("Waifu Truck", dao.getTruck("truck-1").getName());
        assertNull(dao.getTruck("truck-2"));
    }

    private static SupabaseAccountDataAccessObject dao(FakeTransport transport) {
        return new SupabaseAccountDataAccessObject(FakeTransport.client(transport));
    }
}
