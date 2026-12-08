package app;

import data_access.AccountDataAccess;
import data_access.CompletedSalesDataAccess;
import data_access.JsonAccountDataAccessObject;
import data_access.JsonOrderDataAccessObject;
import data_access.MenuDataAccess;
import data_access.OrderDataAccess;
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
    private final AccountDataAccess accountDataAccess;
    private final OrderDataAccess orderDataAccess;

    /** Accounts and orders in JSON files in the data directory, e.g. for tests. */
    public AppContext(Path dataDirectory, CurrentSession session, MenuDataAccess menuDataAccess,
                      CompletedSalesDataAccess salesDataAccess) {
        this(dataDirectory, session, menuDataAccess, salesDataAccess,
                new JsonAccountDataAccessObject(Objects.requireNonNull(dataDirectory, "A data directory is required.")),
                new JsonOrderDataAccessObject(dataDirectory));
    }

    public AppContext(Path dataDirectory, CurrentSession session, MenuDataAccess menuDataAccess,
                      CompletedSalesDataAccess salesDataAccess, AccountDataAccess accountDataAccess,
                      OrderDataAccess orderDataAccess) {
        this.accountDataAccess = Objects.requireNonNull(accountDataAccess,
                "The account data access object is required.");
        this.orderDataAccess = Objects.requireNonNull(orderDataAccess, "The order data access object is required.");
        this.dataDirectory = Objects.requireNonNull(dataDirectory, "A data directory is required.");
        this.session = Objects.requireNonNull(session, "A session is required.");
        this.menuDataAccess = Objects.requireNonNull(menuDataAccess, "The menu data access object is required.");
        this.salesDataAccess = Objects.requireNonNull(salesDataAccess, "The sales data access object is required.");
    }

    /** The local data folder: JSON files when using JSON storage. */
    public Path getDataDirectory() { return dataDirectory; }

    /** The logged-in owner and truck. Pass it to every controller. */
    public CurrentSession getSession() { return session; }

    /** Menu storage, used by menu management, ordering and analysis. */
    public MenuDataAccess getMenuDataAccess() { return menuDataAccess; }

    /** Completed-sale storage, used by the sales summary, ordering and analysis. */
    public CompletedSalesDataAccess getSalesDataAccess() { return salesDataAccess; }

    /** Owners and trucks, used by sign up, login and Settings. */
    public AccountDataAccess getAccountDataAccess() { return accountDataAccess; }

    /** Orders, used by ordering and the cooking board (and readable for priority ranking). */
    public OrderDataAccess getOrderDataAccess() { return orderDataAccess; }
}
