package app;

import audio.SpeechOrderAnnouncer;
import data_access.JsonOrderDataAccessObject;
import data_access.MenuDataAccess;
import data_access.OrderDataAccess;
import interface_adapter.ordering.cancel_order.CancelOrderController;
import interface_adapter.ordering.cancel_order.CancelOrderPresenter;
import interface_adapter.ordering.edit_order.EditOrderController;
import interface_adapter.ordering.edit_order.EditOrderPresenter;
import interface_adapter.ordering.finish_order.FinishOrderController;
import interface_adapter.ordering.finish_order.FinishOrderPresenter;
import interface_adapter.ordering.mark_ready.MarkReadyController;
import interface_adapter.ordering.mark_ready.MarkReadyPresenter;
import interface_adapter.ordering.new_order.MenuOption;
import interface_adapter.ordering.new_order.NewOrderViewModel;
import interface_adapter.ordering.order_board.OrderBoardViewModel;
import interface_adapter.ordering.order_board.OrderTicketRow;
import interface_adapter.ordering.order_board.TicketLine;
import interface_adapter.ordering.place_order.PlaceOrderController;
import interface_adapter.ordering.place_order.PlaceOrderPresenter;
import interface_adapter.ordering.start_cooking.StartCookingController;
import interface_adapter.ordering.start_cooking.StartCookingPresenter;
import interface_adapter.ordering.view_open_orders.ViewOpenOrdersController;
import interface_adapter.ordering.view_open_orders.ViewOpenOrdersPresenter;
import interface_adapter.ordering.view_order_menu.ViewOrderMenuController;
import interface_adapter.ordering.view_order_menu.ViewOrderMenuPresenter;
import interface_adapter.session.CurrentSession;
import java.time.Clock;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.Executor;
import java.util.concurrent.Executors;
import java.util.function.Predicate;
import javax.swing.JTabbedPane;
import javax.swing.SwingUtilities;
import use_case.ordering.cancel_order.CancelOrderInteractor;
import use_case.ordering.edit_order.EditOrderInteractor;
import use_case.ordering.finish_order.FinishOrderInteractor;
import use_case.ordering.mark_ready.MarkReadyInteractor;
import use_case.ordering.mark_ready.OrderAnnouncer;
import use_case.ordering.place_order.PlaceOrderInteractor;
import use_case.ordering.start_cooking.StartCookingInteractor;
import use_case.ordering.view_open_orders.ViewOpenOrdersInteractor;
import use_case.ordering.view_open_orders.ViewOpenOrdersOutputBoundary;
import use_case.ordering.view_open_orders.ViewOpenOrdersOutputData;
import use_case.ordering.view_order_menu.ViewOrderMenuInteractor;
import use_case.ordering.view_order_menu.ViewOrderMenuOutputBoundary;
import use_case.ordering.view_order_menu.ViewOrderMenuOutputData;
import view.ordering.CookingBoardView;
import view.ordering.NewOrderView;

/**
 * Wires ordering and the order lifecycle (Sophie). Adds the "New order" and
 * "Cooking" tabs. Owns the shared order board and the order storage, and exposes
 * them to other modules (e.g. priority ranking) through getters.
 *
 * <p>Orders are always kept in orders.json in the data folder, even when the menu
 * and sales use Supabase.
 *
 * <p>Loading the menu and the open orders can mean a Supabase request, so it runs
 * on a background thread, and the results are handed back to the Swing thread.
 * Switching tabs never waits for the network.
 */
public final class OrderingModule implements AppModule {
    private final AppContext context;
    private final Predicate<String> cancelConfirmation;
    private final Clock clock;
    private final OrderAnnouncer announcer;
    private final Executor loads;
    private final Executor screen;
    private final OrderDataAccess orderDataAccess;
    private final OrderBoardViewModel orderBoardViewModel = new OrderBoardViewModel();
    private final NewOrderViewModel newOrderViewModel = new NewOrderViewModel();

    public OrderingModule(AppContext context) {
        this(context, null);
    }

    /** @param cancelConfirmation asks before cancelling an order; {@code null} asks inside the order */
    public OrderingModule(AppContext context, Predicate<String> cancelConfirmation) {
        this(context, cancelConfirmation, Clock.systemDefaultZone(), new SpeechOrderAnnouncer(),
                backgroundThread(), SwingUtilities::invokeLater);
    }

    /** Tests pass a fixed clock and a silent announcer, and load on the calling thread. */
    public OrderingModule(AppContext context, Predicate<String> cancelConfirmation, Clock clock,
                          OrderAnnouncer announcer) {
        this(context, cancelConfirmation, clock, announcer, Runnable::run, Runnable::run);
    }

    /**
     * @param loads  runs the menu and open-order loads
     * @param screen runs their results, where Swing may be touched
     */
    public OrderingModule(AppContext context, Predicate<String> cancelConfirmation, Clock clock,
                          OrderAnnouncer announcer, Executor loads, Executor screen) {
        this.loads = Objects.requireNonNull(loads);
        this.screen = Objects.requireNonNull(screen);
        this.context = Objects.requireNonNull(context);
        this.cancelConfirmation = cancelConfirmation;
        this.clock = Objects.requireNonNull(clock);
        this.announcer = Objects.requireNonNull(announcer);
        this.orderDataAccess = new JsonOrderDataAccessObject(context.getDataDirectory());
    }

    /** The one order board shared by the ordering presenters, the cooking screen and the priority ranking. */
    public OrderBoardViewModel getOrderBoardViewModel() {
        return orderBoardViewModel;
    }

    /** Order storage, for other areas that read orders (e.g. priority ranking). */
    public OrderDataAccess getOrderDataAccess() {
        return orderDataAccess;
    }

    @Override
    public void addTabs(JTabbedPane tabs) {
        final CurrentSession session = context.getSession();
        final MenuDataAccess menu = context.getMenuDataAccess();
        final OrderBoardViewModel board = orderBoardViewModel;

        final PlaceOrderController place = new PlaceOrderController(new PlaceOrderInteractor(orderDataAccess, menu,
                new PlaceOrderPresenter(board, newOrderViewModel), clock), session);
        final EditOrderController edit = new EditOrderController(new EditOrderInteractor(orderDataAccess, menu,
                new EditOrderPresenter(board, newOrderViewModel)), session);
        final CancelOrderController cancel = new CancelOrderController(new CancelOrderInteractor(orderDataAccess,
                new CancelOrderPresenter(board)), session);
        final StartCookingController start = new StartCookingController(new StartCookingInteractor(
                orderDataAccess, new StartCookingPresenter(board)), session);
        final MarkReadyController ready = new MarkReadyController(new MarkReadyInteractor(orderDataAccess,
                announcer, new MarkReadyPresenter(board), clock), session);
        final FinishOrderController finish = new FinishOrderController(new FinishOrderInteractor(orderDataAccess,
                context.getSalesDataAccess(), new FinishOrderPresenter(board), clock), session);
        final ViewOrderMenuController menuLoader = new ViewOrderMenuController(new ViewOrderMenuInteractor(menu,
                onScreen(new ViewOrderMenuPresenter(newOrderViewModel))), session);
        final ViewOpenOrdersController ordersLoader = new ViewOpenOrdersController(new ViewOpenOrdersInteractor(
                orderDataAccess, onScreen(new ViewOpenOrdersPresenter(board, newOrderViewModel)), clock), session);
        final Runnable reload = () -> loads.execute(() -> {
            menuLoader.execute();
            ordersLoader.execute();
        });

        final NewOrderView newOrder = new NewOrderView(newOrderViewModel, place, edit, menuLoader);
        final CookingBoardView cooking = new CookingBoardView(board, start, ready, finish, cancel, ticket -> {
            newOrder.startEditing(ticket);
            tabs.setSelectedComponent(newOrder);
        }, cancelConfirmation, clock, this::targetMinutes);

        tabs.addTab("New order", newOrder);
        tabs.addTab("Cooking", cooking);
        // The menu can change on the Menu tab, and the order number starts again at 1 each
        // day, so reload both whenever the order screen is opened.
        tabs.addChangeListener(event -> {
            if (tabs.getSelectedComponent() == newOrder) {
                reload.run();
            }
        });
        reload.run();
    }

    /**
     * How long an order should take: its slowest item's prep time from the Menu tab,
     * since items cook side by side. Items no longer on the menu count as 0.
     */
    private int targetMinutes(OrderTicketRow ticket) {
        final Map<String, Integer> prepTimes = new HashMap<>();
        for (MenuOption option : newOrderViewModel.getState().getOptions()) {
            prepTimes.put(option.getId(), option.getPrepTimeMinutes());
        }
        int longest = 0;
        for (TicketLine line : ticket.getLines()) {
            longest = Math.max(longest, prepTimes.getOrDefault(line.getMenuItemId(), 0));
        }
        return longest;
    }

    private static Executor backgroundThread() {
        return Executors.newSingleThreadExecutor(task -> {
            final Thread thread = new Thread(task, "ordering-loads");
            thread.setDaemon(true);
            return thread;
        });
    }

    /** Passes the menu result to the presenter on the Swing thread. */
    private ViewOrderMenuOutputBoundary onScreen(ViewOrderMenuOutputBoundary presenter) {
        return new ViewOrderMenuOutputBoundary() {
            @Override
            public void prepareSuccessView(ViewOrderMenuOutputData outputData) {
                screen.execute(() -> presenter.prepareSuccessView(outputData));
            }

            @Override
            public void prepareFailView(String message) {
                screen.execute(() -> presenter.prepareFailView(message));
            }
        };
    }

    /** Passes the open orders to the presenter on the Swing thread. */
    private ViewOpenOrdersOutputBoundary onScreen(ViewOpenOrdersOutputBoundary presenter) {
        return new ViewOpenOrdersOutputBoundary() {
            @Override
            public void prepareSuccessView(ViewOpenOrdersOutputData outputData) {
                screen.execute(() -> presenter.prepareSuccessView(outputData));
            }

            @Override
            public void prepareFailView(String message) {
                screen.execute(() -> presenter.prepareFailView(message));
            }
        };
    }
}
