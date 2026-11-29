package data_access;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.Optional;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SupabaseConfigTest {
    @TempDir
    Path directory;

    @Test
    void readsEnvFileWithCommentsQuotesAndExport() throws IOException {
        final Path env = directory.resolve(".env");
        Files.writeString(env, "# Supabase\n\nexport SUPABASE_URL=\"https://abc.supabase.co/\"\n"
                + "SUPABASE_ANON_KEY='key-from-file'\nOTHER=x\n");
        final SupabaseConfig config = SupabaseConfig.load(Map.of(), env).orElseThrow();
        assertEquals("https://abc.supabase.co", config.getUrl());
        assertEquals("key-from-file", config.getAnonKey());
        assertFalse(config.toString().contains("key-from-file"));
    }

    @Test
    void environmentWinsOverFile() throws IOException {
        final Path env = directory.resolve(".env");
        Files.writeString(env, "SUPABASE_URL=https://file.supabase.co\nSUPABASE_ANON_KEY=file-key\n");
        final SupabaseConfig config = SupabaseConfig.load(
                Map.of("SUPABASE_URL", "https://env.supabase.co", "SUPABASE_ANON_KEY", " "), env).orElseThrow();
        assertEquals("https://env.supabase.co", config.getUrl());
        assertEquals("file-key", config.getAnonKey());
    }

    @Test
    void missingFileOrBlankValuesMeanNoConfig() throws IOException {
        assertTrue(SupabaseConfig.load(Map.of(), directory.resolve("missing.env")).isEmpty());
        final Path env = directory.resolve(".env");
        Files.writeString(env, "SUPABASE_URL=https://abc.supabase.co\nSUPABASE_ANON_KEY=\n");
        final Optional<SupabaseConfig> config = SupabaseConfig.load(Map.of(), env);
        assertTrue(config.isEmpty());
    }

    @Test
    void constructorRejectsBlankValues() {
        assertThrows(IllegalArgumentException.class, () -> new SupabaseConfig(" ", "key"));
        assertThrows(IllegalArgumentException.class, () -> new SupabaseConfig("https://abc.supabase.co", null));
    }
}
