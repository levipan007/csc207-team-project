package entity;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class TruckTest {

    @Test
    void createTruckWithValidInfo() {
        Truck truck = new Truck("t1", "o1", "Taco Time", "Mexican");
        assertEquals("t1", truck.getId());
        assertEquals("o1", truck.getOwnerId());
        assertEquals("Taco Time", truck.getName());
        assertEquals("Mexican", truck.getCuisine());
    }

    @Test
    void cuisineIsOptional() {
        Truck truck = new Truck("t1", "o1", "Taco Time", null);
        assertEquals("", truck.getCuisine());
    }

    @Test
    void missingNameThrowsException() {
        assertThrows(IllegalArgumentException.class, () -> new Truck("t1", "o1", "", "Mexican"));
        assertThrows(IllegalArgumentException.class, () -> new Truck("t1", "o1", null, "Mexican"));
    }

    @Test
    void missingIdsThrowException() {
        assertThrows(IllegalArgumentException.class, () -> new Truck("", "o1", "Taco Time", ""));
        assertThrows(IllegalArgumentException.class, () -> new Truck("t1", " ", "Taco Time", ""));
    }

    @Test
    void withDetailsChangesOnlyNameAndCuisine() {
        Truck truck = new Truck("t1", "o1", "Taco Time", "");
        Truck changed = truck.withDetails("Taco Palace", "Mexican");
        assertEquals("Taco Palace", changed.getName());
        assertEquals("Mexican", changed.getCuisine());
        assertEquals("o1", changed.getOwnerId());
        assertEquals("Taco Time", truck.getName());
        assertThrows(IllegalArgumentException.class, () -> truck.withDetails(" ", ""));
    }
}
