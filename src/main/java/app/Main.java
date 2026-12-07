package app;

import data_access.SupabaseAccountDataAccessObject;
import data_access.SupabaseClient;
import data_access.SupabaseCompletedSalesDataAccessObject;
import data_access.SupabaseConfig;
import data_access.SupabaseMenuDataAccessObject;
import data_access.SupabaseOrderDataAccessObject;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Optional;
import javax.swing.JOptionPane;
import javax.swing.SwingUtilities;
import javax.swing.UIManager;

/** Starts TruckTrack. Use --truck-id to skip the login screen while developing. */
public final class Main {
    private static final String USAGE = "TruckTrack: --data-dir PATH --truck-id ID --storage json|supabase\n"
            + "  Starts on the login screen. Giving --truck-id skips login (development mode,\n"
            + "  always local JSON storage).\n"
            + "  --storage defaults to supabase when SUPABASE_URL and SUPABASE_ANON_KEY are set\n"
            + "  (in the environment or ./.env), otherwise json.";

    private Main() {
    }

    public static void main(String[] args) {
        Path dataDirectory = Paths.get("data");
        String truckId = "truck-1";
        String storage = null;
        boolean requireLogin = true;
        for (int index = 0; index < args.length; index++) {
            final String option = args[index];
            if ("--help".equals(option)) {
                System.out.println(USAGE);
                return;
            }
            if (!("--data-dir".equals(option) || "--truck-id".equals(option) || "--storage".equals(option))
                    || index + 1 >= args.length) {
                throw new IllegalArgumentException("Expected --data-dir PATH, --truck-id ID or --storage TYPE. "
                        + "Use --help.");
            }
            final String value = args[++index];
            if (value.trim().isEmpty()) {
                throw new IllegalArgumentException("Option values cannot be blank.");
            }
            if ("--data-dir".equals(option)) {
                dataDirectory = Paths.get(value);
            }
            else if ("--truck-id".equals(option)) {
                truckId = value;
                requireLogin = false;
            }
            else if ("json".equals(value) || "supabase".equals(value)) {
                storage = value;
            }
            else {
                throw new IllegalArgumentException("--storage must be json or supabase.");
            }
        }
        if (!requireLogin) {
            // Supabase only shows a truck's rows to its logged-in owner, so skipping
            // login means local files.
            if ("supabase".equals(storage)) {
                throw new IllegalArgumentException("--truck-id skips login, and Supabase needs a login. "
                        + "Leave out --truck-id, or use --storage json.");
            }
            storage = "json";
        }
        final AppBuilder builder = chooseStorage(dataDirectory, truckId, storage);
        final boolean startWithLogin = requireLogin;
        SwingUtilities.invokeLater(() -> {
            try {
                UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
                builder.build(startWithLogin).setVisible(true);
            }
            catch (Exception exception) {
                JOptionPane.showMessageDialog(null,
                        "TruckTrack could not start: " + exception.getMessage(),
                        "Unable to start", JOptionPane.ERROR_MESSAGE);
            }
        });
    }

    private static AppBuilder chooseStorage(Path dataDirectory, String truckId, String storage) {
        if ("json".equals(storage)) {
            return json(dataDirectory, truckId);
        }
        final Optional<SupabaseConfig> config = SupabaseConfig.load(Paths.get(".env"));
        if (config.isEmpty()) {
            if ("supabase".equals(storage)) {
                throw new IllegalStateException("--storage supabase needs SUPABASE_URL and SUPABASE_ANON_KEY, "
                        + "in the environment or ./.env (see .env.example).");
            }
            return json(dataDirectory, truckId);
        }
        System.out.println("Using Supabase storage at " + config.get().getUrl());
        final SupabaseClient client = new SupabaseClient(config.get());
        return new AppBuilder(dataDirectory, truckId, null,
                new SupabaseMenuDataAccessObject(client), new SupabaseCompletedSalesDataAccessObject(client),
                new SupabaseAccountDataAccessObject(client), new SupabaseOrderDataAccessObject(client));
    }

    private static AppBuilder json(Path dataDirectory, String truckId) {
        System.out.println("Using JSON storage in " + dataDirectory.toAbsolutePath().normalize());
        return new AppBuilder(dataDirectory, truckId);
    }
}
