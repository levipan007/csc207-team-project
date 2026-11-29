package app;

import data_access.CompletedSalesDataAccess;
import data_access.MenuDataAccess;
import interface_adapter.session.CurrentSession;
import java.nio.file.Path;
import java.util.Objects;

/**
 * Objects shared by more than one area, created once in {@link AppBuilder}.
 * The data access objects are JSON or Supabase, chosen in {@link AppBuilder}.
 */
public final class AppContext {
    private final Path dataDirectory;
    private final CurrentSession session;
    private final MenuDataAccess menuDataAccess;
    private final CompletedSalesDataAccess salesDataAccess;

    public AppContext(Path dataDirectory, CurrentSession session, MenuDataAccess menuDataAccess,
                      CompletedSalesDataAccess salesDataAccess) {
        this.dataDirectory = Objects.requireNonNull(dataDirectory, "A data directory is required.");
        this.session = Objects.requireNonNull(session, "A session is required.");
        this.menuDataAccess = Objects.requireNonNull(menuDataAccess, "The menu data access object is required.");
        this.salesDataAccess = Objects.requireNonNull(salesDataAccess, "The sales data access object is required.");
    }

    /** The local data folder: JSON files when using JSON storage, and local images either way. */
    public Path getDataDirectory() { return dataDirectory; }

    /** The logged-in owner and truck. Pass it to every controller. */
    public CurrentSession getSession() { return session; }

    /** Menu storage, used by menu management, ordering and analysis. */
    public MenuDataAccess getMenuDataAccess() { return menuDataAccess; }

    /** Completed-sale storage, used by the sales summary, ordering and analysis. */
    public CompletedSalesDataAccess getSalesDataAccess() { return salesDataAccess; }
}
