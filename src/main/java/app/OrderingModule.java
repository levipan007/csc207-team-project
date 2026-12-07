package app;

import interface_adapter.ordering.new_order.MenuOption;
import interface_adapter.ordering.order_board.OrderBoardViewModel;
import interface_adapter.ordering.preview.PreviewOrderingController;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;
import javax.swing.JTabbedPane;
import view.ordering.CookingBoardView;
import view.ordering.NewOrderView;

/**
 * Wires ordering and the order lifecycle (Sophie). Adds the "New order" and "Cooking" tabs.
 * Owns the shared order board, and exposes the controllers other modules need
 * through getters.
 *
 * <p>Until the ordering use cases exist, the screens run on sample menu items and
 * tickets from the Figma mid-fi, through {@link PreviewOrderingController}.
 */
public final class OrderingModule implements AppModule {
    private final AppContext context;
    private final Clock clock;
    private final OrderBoardViewModel orderBoardViewModel = new OrderBoardViewModel();
    private final PreviewOrderingController previewController;

    public OrderingModule(AppContext context) {
        this(context, Clock.systemDefaultZone());
    }

    public OrderingModule(AppContext context, Clock clock) {
        this.context = Objects.requireNonNull(context);
        this.clock = Objects.requireNonNull(clock);
        previewController = new PreviewOrderingController(orderBoardViewModel, clock, 515);
        seedSampleTickets();
    }

    /** The one order board shared by the ordering presenters, the cooking screen and the priority ranking. */
    public OrderBoardViewModel getOrderBoardViewModel() {
        return orderBoardViewModel;
    }

    /** Places and advances orders until the real ordering controllers replace it. */
    public PreviewOrderingController getPreviewController() {
        return previewController;
    }

    public Clock getClock() {
        return clock;
    }

    @Override
    public void addTabs(JTabbedPane tabs) {
        tabs.addTab("New order", new NewOrderView(sampleMenu(), previewController));
        tabs.addTab("Cooking", new CookingBoardView(orderBoardViewModel, previewController, clock));
    }

    // TODO(ordering): read the truck's menu through a use case instead of sample items.
    private static List<MenuOption> sampleMenu() {
        return Arrays.asList(
                new MenuOption("burger", "Burger", 1250, "Mains", true),
                new MenuOption("fried-rice", "Fried rice", 1100, "Mains", true),
                new MenuOption("tacos", "Tacos (3)", 1000, "Mains", true),
                new MenuOption("poutine", "Poutine", 950, "Mains", true),
                new MenuOption("fries", "Fries", 500, "Sides", true),
                new MenuOption("spring-rolls", "Spring rolls", 600, "Sides", false),
                new MenuOption("pop", "Pop", 250, "Drinks", true),
                new MenuOption("lemonade", "Lemonade", 350, "Drinks", true),
                new MenuOption("water", "Water", 150, "Drinks", true),
                new MenuOption("churros", "Churros", 450, "Desserts", false));
    }

    private void seedSampleTickets() {
        seed(509, 15, "READY", "1 × Burger", "1 × Fries");
        seed(510, 12, "IN_PROGRESS", "2 × Burger (No onions)", "1 × Pop", "1 × Fried rice");
        seed(511, 9, "IN_PROGRESS", "1 × Poutine", "2 × Lemonade");
        seed(514, 6, "IN_PROGRESS", "2 × Churros");
        seed(512, 4, "PLACED", "3 × Tacos (No cilantro)");
        seed(513, 2, "PLACED", "1 × Fried rice", "1 × Spring rolls", "1 × Water");
    }

    private void seed(int number, int minutesAgo, String status, String... lines) {
        final Instant placedAt = clock.instant().minus(Duration.ofMinutes(minutesAgo));
        previewController.seed(number, Arrays.asList(lines), status, placedAt);
    }
}
