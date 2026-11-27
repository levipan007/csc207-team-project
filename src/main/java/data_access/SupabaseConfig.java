package data_access;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

/** The Supabase project URL and anon key, read from the environment or a .env file. */
public final class SupabaseConfig {
    static final String URL_KEY = "SUPABASE_URL";
    static final String ANON_KEY = "SUPABASE_ANON_KEY";

    private final String url;
    private final String anonKey;

    public SupabaseConfig(String url, String anonKey) {
        if (url == null || url.trim().isEmpty() || anonKey == null || anonKey.trim().isEmpty()) {
            throw new IllegalArgumentException("A Supabase URL and anon key are required.");
        }
        String clean = url.trim();
        while (clean.endsWith("/")) {
            clean = clean.substring(0, clean.length() - 1);
        }
        this.url = clean;
        this.anonKey = anonKey.trim();
    }

    /** Environment variables win over the .env file; empty when either value is missing. */
    public static Optional<SupabaseConfig> load(Path envFile) {
        return load(System.getenv(), envFile);
    }

    static Optional<SupabaseConfig> load(Map<String, String> environment, Path envFile) {
        final Map<String, String> file = readEnvFile(Objects.requireNonNull(envFile));
        final String url = pick(environment, file, URL_KEY);
        final String key = pick(environment, file, ANON_KEY);
        if (url == null || key == null) {
            return Optional.empty();
        }
        return Optional.of(new SupabaseConfig(url, key));
    }

    public String getUrl() {
        return url;
    }

    String getAnonKey() {
        return anonKey;
    }

    @Override
    public String toString() {
        // Never print the key.
        return "SupabaseConfig[" + url + "]";
    }

    private static String pick(Map<String, String> environment, Map<String, String> file, String name) {
        final String fromEnvironment = environment.get(name);
        if (fromEnvironment != null && !fromEnvironment.trim().isEmpty()) {
            return fromEnvironment.trim();
        }
        final String fromFile = file.get(name);
        if (fromFile != null && !fromFile.isEmpty()) {
            return fromFile;
        }
        return null;
    }

    private static Map<String, String> readEnvFile(Path envFile) {
        final Map<String, String> values = new HashMap<>();
        if (!Files.isRegularFile(envFile)) {
            return values;
        }
        try {
            for (String line : Files.readAllLines(envFile, StandardCharsets.UTF_8)) {
                String trimmed = line.trim();
                if (trimmed.isEmpty() || trimmed.startsWith("#")) {
                    continue;
                }
                if (trimmed.startsWith("export ")) {
                    trimmed = trimmed.substring(7).trim();
                }
                final int equals = trimmed.indexOf('=');
                if (equals <= 0) {
                    continue;
                }
                values.put(trimmed.substring(0, equals).trim(), unquote(trimmed.substring(equals + 1).trim()));
            }
        }
        catch (IOException | SecurityException exception) {
            throw new IllegalStateException("Cannot read " + envFile.getFileName() + ".", exception);
        }
        return values;
    }

    private static String unquote(String value) {
        if (value.length() >= 2 && (value.startsWith("\"") && value.endsWith("\"")
                || value.startsWith("'") && value.endsWith("'"))) {
            return value.substring(1, value.length() - 1);
        }
        return value;
    }
}
