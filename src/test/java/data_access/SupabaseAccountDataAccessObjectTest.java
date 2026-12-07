package data_access;

import entity.Owner;
import entity.Truck;
import org.junit.jupiter.api.Test;
import use_case.shared.DataAccessException;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SupabaseAccountDataAccessObjectTest {
    private static final String OWNER_ROW = "[{\"id\":\"owner-1\",\"username\":\"sophie\","
            + "\"password_hash\":\"hash\",\"display_name\":\"Sophie\",\"email\":\"\",\"truck_id\":\"truck-1\"}]";

    @Test
    void looksUpOwnersByLowerCaseUsername() {
        final FakeTransport transport = new FakeTransport().reply(200, OWNER_ROW).reply(200, "[]");
        final SupabaseAccountDataAccessObject dao = new SupabaseAccountDataAccessObject(FakeTransport.client(transport));

        final Owner owner = dao.getByUsername("  Sophie ");
        assertEquals("owner-1", owner.getId());
        assertEquals("hash", owner.getPasswordHash());
        assertEquals("truck-1", owner.getTruckId());
        assertEquals("username=eq.sophie", transport.requests.get(0).uri().getQuery());
        assertFalse(dao.existsByUsername("nobody"));
    }

    @Test
    void signingUpSavesTheOwnerThenTheTruck() {
        final FakeTransport transport = new FakeTransport().reply(200, "[]").reply(201, "").reply(201, "");
        new SupabaseAccountDataAccessObject(FakeTransport.client(transport)).save(
                new Owner("owner-1", "Sophie", "hash", "Sophie", "", "truck-1"),
                new Truck("truck-1", "owner-1", "Waifu Truck", "Snacks"));

        assertTrue(transport.requests.get(1).uri().getPath().endsWith("/owners"));
        assertTrue(transport.bodies.get(1).contains("\"password_hash\":\"hash\""));
        assertTrue(transport.bodies.get(1).contains("\"username\":\"sophie\""));
        assertTrue(transport.requests.get(2).uri().getPath().endsWith("/trucks"));
        assertTrue(transport.bodies.get(2).contains("\"name\":\"Waifu Truck\""));
    }

    @Test
    void aTakenUsernameIsRefusedBeforeAnythingIsWritten() {
        final FakeTransport transport = new FakeTransport().reply(200, OWNER_ROW);
        final SupabaseAccountDataAccessObject dao = new SupabaseAccountDataAccessObject(FakeTransport.client(transport));
        final DataAccessException error = assertThrows(DataAccessException.class, () -> dao.save(
                new Owner("owner-2", "sophie", "other", "Someone", "", "truck-2"),
                new Truck("truck-2", "owner-2", "Other Truck", "")));
        assertEquals("That username is already taken.", error.getMessage());
        assertEquals(1, transport.requests.size());
    }

    @Test
    void ownerAndTruckMustBelongTogether() {
        final SupabaseAccountDataAccessObject dao = new SupabaseAccountDataAccessObject(
                FakeTransport.client(new FakeTransport()));
        assertThrows(DataAccessException.class, () -> dao.save(
                new Owner("owner-1", "sophie", "hash", "Sophie", "", "truck-1"),
                new Truck("truck-9", "owner-1", "Waifu Truck", "")));
    }

    @Test
    void renamingTheTruckNeedsItsOwnerAndUpdatesTheRow() {
        final FakeTransport transport = new FakeTransport().reply(200, OWNER_ROW).reply(201, "")
                .reply(200, "[]");
        final SupabaseAccountDataAccessObject dao = new SupabaseAccountDataAccessObject(FakeTransport.client(transport));
        dao.saveTruck(new Truck("truck-1", "owner-1", "Taco Palace", "Mexican"));
        assertTrue(transport.bodies.get(1).contains("\"name\":\"Taco Palace\""));

        assertThrows(DataAccessException.class, () -> dao.saveTruck(new Truck("truck-2", "ghost", "X", "")));
    }

    @Test
    void readsTrucksAndReportsMissingOnes() {
        final FakeTransport transport = new FakeTransport()
                .reply(200, "[{\"id\":\"truck-1\",\"owner_id\":\"owner-1\",\"name\":\"Waifu Truck\",\"cuisine\":\"\"}]")
                .reply(200, "[]");
        final SupabaseAccountDataAccessObject dao = new SupabaseAccountDataAccessObject(FakeTransport.client(transport));
        assertEquals("Waifu Truck", dao.getTruck("truck-1").getName());
        assertNull(dao.getTruck("truck-2"));
    }
}
