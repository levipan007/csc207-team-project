package data_access;

import entity.Owner;
import entity.Truck;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import use_case.shared.DataAccessException;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class JsonAccountDataAccessObjectTest {
    @TempDir
    Path directory;

    @Test
    void savedAccountsAreThereAfterReopening() {
        new JsonAccountDataAccessObject(directory).save(owner("o1", "talha", "t1"),
                new Truck("t1", "o1", "Taco Time", "Mexican"));

        JsonAccountDataAccessObject reopened = new JsonAccountDataAccessObject(directory);
        assertTrue(reopened.existsByUsername("TALHA"));
        assertFalse(reopened.existsByUsername("levi"));
        Owner owner = reopened.getByUsername("talha");
        assertEquals("o1", owner.getId());
        assertEquals("hash", owner.getPasswordHash());
        assertEquals("talha@mail.com", owner.getEmail());
        Truck truck = reopened.getTruck("t1");
        assertEquals("Taco Time", truck.getName());
        assertEquals("Mexican", truck.getCuisine());
        assertNull(reopened.getTruck("missing"));
        assertNull(reopened.getByUsername("missing"));
    }

    @Test
    void savingTheSameOwnerAgainReplacesTheRow() {
        JsonAccountDataAccessObject accounts = new JsonAccountDataAccessObject(directory);
        accounts.save(owner("o1", "talha", "t1"), new Truck("t1", "o1", "Taco Time", ""));
        accounts.save(owner("o1", "talha", "t1"), new Truck("t1", "o1", "Taco Palace", ""));
        accounts.save(owner("o2", "levi", "t2"), new Truck("t2", "o2", "Burger Bus", ""));

        assertEquals("Taco Palace", accounts.getTruck("t1").getName());
        assertEquals("Burger Bus", accounts.getTruck("t2").getName());
    }

    @Test
    void saveOwnerAndSaveTruckChangeOnlyTheirPart() {
        JsonAccountDataAccessObject accounts = new JsonAccountDataAccessObject(directory);
        accounts.save(owner("o1", "talha", "t1"), new Truck("t1", "o1", "Taco Time", ""));

        accounts.saveOwner(accounts.getOwner("o1").withProfile("Talha Efe", ""));
        accounts.saveTruck(accounts.getTruck("t1").withDetails("Taco Palace", "Mexican"));

        JsonAccountDataAccessObject reopened = new JsonAccountDataAccessObject(directory);
        assertEquals("Talha Efe", reopened.getOwner("o1").getDisplayName());
        assertEquals("hash", reopened.getOwner("o1").getPasswordHash());
        assertEquals("Taco Palace", reopened.getTruck("t1").getName());
        assertEquals("Mexican", reopened.getTruck("t1").getCuisine());
        assertNull(reopened.getOwner("missing"));
        assertThrows(DataAccessException.class, () -> reopened.saveTruck(new Truck("t9", "nobody", "X", "")));
    }

    @Test
    void refusesADuplicateUsername() {
        JsonAccountDataAccessObject accounts = new JsonAccountDataAccessObject(directory);
        accounts.save(owner("o1", "talha", "t1"), new Truck("t1", "o1", "Taco Time", ""));
        assertThrows(DataAccessException.class, () -> accounts.save(owner("o2", "talha", "t2"),
                new Truck("t2", "o2", "Other", "")));
    }

    @Test
    void refusesATruckOfAnotherOwner() {
        JsonAccountDataAccessObject accounts = new JsonAccountDataAccessObject(directory);
        assertThrows(DataAccessException.class, () -> accounts.save(owner("o1", "talha", "t1"),
                new Truck("t1", "someone-else", "Taco Time", "")));
    }

    @Test
    void brokenFileIsReportedAndNotReset() throws Exception {
        Path file = directory.resolve("accounts.json");
        Files.writeString(file, "{ not json", StandardCharsets.UTF_8);
        JsonAccountDataAccessObject accounts = new JsonAccountDataAccessObject(directory);
        assertThrows(DataAccessException.class, () -> accounts.getByUsername("talha"));
        assertEquals("{ not json", Files.readString(file, StandardCharsets.UTF_8));
    }

    private static Owner owner(String id, String username, String truckId) {
        return new Owner(id, username, "hash", "Talha", "talha@mail.com", truckId);
    }
}
