package app;

import data_access.AccountDataAccess;
import data_access.CompletedSalesDataAccess;
import data_access.JsonAccountDataAccessObject;
import data_access.JsonCompletedSalesDataAccessObject;
import data_access.JsonOrderDataAccessObject;
import data_access.JsonMenuDataAccessObject;
import data_access.MenuDataAccess;
import data_access.OrderDataAccess;
import interface_adapter.ViewManagerModel;
import interface_adapter.accounts.logged_in.LoggedInViewModel;
import interface_adapter.accounts.login.LoginViewModel;
import interface_adapter.session.CurrentSession;
import java.awt.CardLayout;
import java.awt.Dimension;
import java.nio.file.Path;
import java.util.List;
import java.util.Objects;
import java.util.function.Predicate;
import javax.swing.JFrame;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JTabbedPane;
import javax.swing.WindowConstants;
import view.ViewManager;
import view.shell.AppShell;

/**
 * Builds the app: creates the shared {@link AppContext} and asks each area's
 * module to add its tabs. Feature wiring belongs in the modules, not here.
 */
public final class AppBuilder {
    private static final String START_TAB = "New order";

    private final Path dataDirectory;
    private final String truckId;
    private final Predicate<String> archiveConfirmation;
    private final MenuDataAccess menuDataAccess;
    private final CompletedSalesDataAccess salesDataAccess;
    private final AccountDataAccess accountDataAccess;
    private final OrderDataAccess orderDataAccess;
    private AppShell openShell;

    public AppBuilder(Path dataDirectory, String truckId) {
        this(dataDirectory, truckId, null);
    }

    /** Supplies a confirmation policy for tests or an embedding application. */
    public AppBuilder(Path dataDirectory, String truckId, Predicate<String> archiveConfirmation) {
        this(dataDirectory, truckId, archiveConfirmation,
                new JsonMenuDataAccessObject(Objects.requireNonNull(dataDirectory, "A data directory is required.")),
                new JsonCompletedSalesDataAccessObject(dataDirectory));
    }

    /** Uses the given menu and sales storage, with accounts and orders in JSON files. */
    public AppBuilder(Path dataDirectory, String truckId, Predicate<String> archiveConfirmation,
                      MenuDataAccess menuDataAccess, CompletedSalesDataAccess salesDataAccess) {
        this(dataDirectory, truckId, archiveConfirmation, menuDataAccess, salesDataAccess,
                new JsonAccountDataAccessObject(Objects.requireNonNull(dataDirectory, "A data directory is required.")),
                new JsonOrderDataAccessObject(dataDirectory));
    }

    /** Uses the given storage for everything, e.g. the Supabase data access objects. */
    public AppBuilder(Path dataDirectory, String truckId, Predicate<String> archiveConfirmation,
                      MenuDataAccess menuDataAccess, CompletedSalesDataAccess salesDataAccess,
                      AccountDataAccess accountDataAccess, OrderDataAccess orderDataAccess) {
        this.accountDataAccess = Objects.requireNonNull(accountDataAccess,
                "The account data access object is required.");
        this.orderDataAccess = Objects.requireNonNull(orderDataAccess, "The order data access object is required.");
        this.dataDirectory = Objects.requireNonNull(dataDirectory, "A data directory is required.");
        if (truckId == null || truckId.trim().isEmpty()) {
            throw new IllegalArgumentException("A truck ID is required.");
        }
        this.truckId = truckId.trim();
        this.archiveConfirmation = archiveConfirmation;
        this.menuDataAccess = Objects.requireNonNull(menuDataAccess, "The menu data access object is required.");
        this.salesDataAccess = Objects.requireNonNull(salesDataAccess, "The sales data access object is required.");
    }

    /**
     * Development mode: skips the login screen and uses the truck ID given on the
     * command line. The tests use this too.
     */
    public JTabbedPane buildPanel() {
        final CurrentSession session = new CurrentSession();
        session.logIn("dev-owner", truckId);
        final AppContext context = new AppContext(dataDirectory, session, menuDataAccess, salesDataAccess,
                accountDataAccess, orderDataAccess);
        return buildTabs(context, new AccountsModule(context));
    }

    /**
     * Starts on the login screen. A ViewManager switches between the login, sign up
     * and logged-in screens, like in the course ca-login example. The tabs are built
     * after the owner logs in, so they use that owner's truck.
     */
    public JPanel buildWithLogin() {
        final CurrentSession session = new CurrentSession();
        final AppContext context = new AppContext(dataDirectory, session, menuDataAccess, salesDataAccess,
                accountDataAccess, orderDataAccess);
        final AccountsModule accounts = new AccountsModule(context);
        final CardLayout cardLayout = new CardLayout();
        final JPanel views = new JPanel(cardLayout);
        final ViewManagerModel viewManagerModel = new ViewManagerModel();

        // One listener for the whole run, so a rename in Settings reaches whichever shell is open.
        accounts.onTruckNameChanged(name -> {
            if (openShell != null) {
                openShell.setTruckName(name);
            }
        });

        // Added before the ViewManager, so the tabs exist before it shows them.
        viewManagerModel.addListener(() -> {
            if (openShell != null) {
                views.remove(openShell);
                openShell = null;
            }
            if (LoggedInViewModel.VIEW_NAME.equals(viewManagerModel.getCurrentViewName())) {
                openShell = new AppShell(buildTabs(context, accounts), accounts.getTruckName(),
                        START_TAB, accounts::logOut);
                views.add(openShell, LoggedInViewModel.VIEW_NAME);
            }
        });
        new ViewManager(views, cardLayout, viewManagerModel);
        accounts.addAccountViews(views, viewManagerModel);

        viewManagerModel.setState(LoginViewModel.VIEW_NAME);
        viewManagerModel.notifyViewChanged();
        return views;
    }

    private JTabbedPane buildTabs(AppContext context, AccountsModule accounts) {
        final OrderingModule ordering = new OrderingModule(context, archiveConfirmation);
        final List<AppModule> modules = List.of(
                new MenuModule(context, archiveConfirmation),
                ordering,
                new AnalysisModule(context, ordering),
                accounts);

        final JTabbedPane tabs = new JTabbedPane();
        for (AppModule module : modules) {
            module.addTabs(tabs);
        }
        return tabs;
    }

    /** Opens the app in development mode (no login). */
    public JFrame build() {
        return build(false);
    }

    /** Opens the app, starting on the login screen when {@code requireLogin} is true. */
    public JFrame build(boolean requireLogin) {
        final JFrame frame = new JFrame("TruckTrack");
        frame.setDefaultCloseOperation(WindowConstants.DISPOSE_ON_CLOSE);
        if (requireLogin) {
            frame.setContentPane(buildWithLogin());
        }
        else {
            // Development mode: nobody logged in, so there is nobody to log out.
            frame.setContentPane(new AppShell(buildPanel(), truckId, START_TAB,
                    () -> JOptionPane.showMessageDialog(frame, "Development mode has no login to leave.",
                            "Log out", JOptionPane.INFORMATION_MESSAGE)));
        }
        frame.setMinimumSize(new Dimension(950, 660));
        frame.setSize(1180, 780);
        frame.setLocationRelativeTo(null);
        return frame;
    }
}
