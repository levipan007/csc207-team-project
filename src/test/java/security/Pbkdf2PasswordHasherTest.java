package security;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class Pbkdf2PasswordHasherTest {
    private final Pbkdf2PasswordHasher hasher = new Pbkdf2PasswordHasher();

    @Test
    void hashMatchesOnlyTheSamePassword() {
        String hash = hasher.hash("secret123");
        assertFalse(hash.contains("secret123"));
        assertTrue(hasher.matches("secret123", hash));
        assertFalse(hasher.matches("secret124", hash));
    }

    @Test
    void samePasswordGetsADifferentHashEachTime() {
        // Different random salt each time.
        assertNotEquals(hasher.hash("secret123"), hasher.hash("secret123"));
    }

    @Test
    void badStoredHashesNeverMatch() {
        assertFalse(hasher.matches("secret123", null));
        assertFalse(hasher.matches(null, hasher.hash("secret123")));
        assertFalse(hasher.matches("secret123", "secret123"));
        assertFalse(hasher.matches("secret123", "pbkdf2$abc$def$ghi"));
        assertFalse(hasher.matches("secret123", "pbkdf2$1000$%%%$%%%"));
        assertThrows(IllegalArgumentException.class, () -> hasher.hash(null));
    }
}
