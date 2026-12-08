package view.ordering;

import interface_adapter.ordering.cancel_order.CancelOrderController;
import interface_adapter.ordering.finish_order.FinishOrderController;
import interface_adapter.ordering.mark_ready.MarkReadyController;
import interface_adapter.ordering.order_board.OrderBoardState;
import interface_adapter.ordering.order_board.OrderBoardViewModel;
import interface_adapter.ordering.order_board.OrderBoardViewModelListener;
import interface_adapter.ordering.order_board.OrderTicketRow;
import interface_adapter.ordering.order_board.TicketLine;
import interface_adapter.ordering.start_cooking.StartCookingController;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.time.Clock;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.function.Consumer;
import java.util.function.Predicate;
import java.util.function.ToIntFunction;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.Timer;
import view.theme.Overlay;
import view.theme.PillButton;
import view.theme.RoundedPanel;
import view.theme.ScrollablePanel;
import view.theme.Theme;

/**
 * The Figma "v2 / Cooking" board: New, In progress and Ready lanes of ticket
 * cards. It redraws whenever the shared order board changes. Each ticket's timer
 * counts up every second, green while it is under the order's prep time, yellow
 * once it is over, and red from two minutes over. Each ticket has one button for the next step.
 * Clicking the ticket opens the order: the full receipt, and for new and
 * in-progress orders, Edit (on the New order tab) and Cancel.
 */
public final class CookingBoardView extends JPanel implements OrderBoardViewModelListener {
    private static final String[][] LANES = {
        {"PLACED", "New", "Start cooking", "New orders show up here."},
        {"IN_PROGRESS", "In progress", "Mark ready", "Start cooking an order to move it here."},
        {"READY", "Ready", "Hand over", "Ready orders wait here until they're handed over."},
    };

    private final OrderBoardViewModel viewModel;
    private final StartCookingController startCooking;
    private final MarkReadyController markReady;
    private final FinishOrderController finishOrder;
    private final CancelOrderController cancelOrder;
    private final Consumer<OrderTicketRow> editOrder;
    private final Predicate<String> cancelConfirmation;
    private final Clock clock;
    private final JLabel message = new JLabel(" ");
    private final JPanel[] laneBodies = new JPanel[LANES.length];
    private final JLabel[] laneCounts = new JLabel[LANES.length];
    private final ToIntFunction<OrderTicketRow> targetMinutes;
    private final List<TicketTimer> timers = new ArrayList<>();
    private final Timer ticker = new Timer(1000, event -> refreshTimers());
    private Overlay details;
    /** Updates the open order's elapsed time; null when no order is open. */
    private Runnable detailsTick;

    /**
     * @param editOrder          opens a ticket's order for editing
     * @param cancelConfirmation asks before cancelling, given the order's label; {@code null} asks inside the order
     */
    public CookingBoardView(OrderBoardViewModel viewModel, StartCookingController startCooking,
                            MarkReadyController markReady, FinishOrderController finishOrder,
                            CancelOrderController cancelOrder, Consumer<OrderTicketRow> editOrder,
                            Predicate<String> cancelConfirmation, Clock clock) {
        this(viewModel, startCooking, markReady, finishOrder, cancelOrder, editOrder, cancelConfirmation, clock,
                row -> 0);
    }

    /** @param targetMinutes how long an order should take; 0 leaves its timer grey */
    public CookingBoardView(OrderBoardViewModel viewModel, StartCookingController startCooking,
                            MarkReadyController markReady, FinishOrderController finishOrder,
                            CancelOrderController cancelOrder, Consumer<OrderTicketRow> editOrder,
                            Predicate<String> cancelConfirmation, Clock clock,
                            ToIntFunction<OrderTicketRow> targetMinutes) {
        super(new BorderLayout(0, 20));
        this.targetMinutes = Objects.requireNonNull(targetMinutes);
        this.viewModel = Objects.requireNonNull(viewModel);
        this.startCooking = Objects.requireNonNull(startCooking);
        this.markReady = Objects.requireNonNull(markReady);
        this.finishOrder = Objects.requireNonNull(finishOrder);
        this.cancelOrder = Objects.requireNonNull(cancelOrder);
        this.editOrder = Objects.requireNonNull(editOrder);
        this.cancelConfirmation = cancelConfirmation;
        this.clock = Objects.requireNonNull(clock);
        setBackground(Theme.BG_CANVAS);
        setBorder(BorderFactory.createEmptyBorder(24, 24, 24, 24));
        final JLabel title = new JLabel("Cooking board");
        title.setFont(Theme.bold(22));
        title.setForeground(Theme.TEXT_PRIMARY);
        message.setName("cooking.message");
        message.setFont(Theme.medium(14));
        final JPanel header = new JPanel(new BorderLayout(16, 0));
        header.setOpaque(false);
        header.add(title, BorderLayout.WEST);
        header.add(message, BorderLayout.CENTER);
        add(header, BorderLayout.NORTH);
        final JPanel board = new JPanel(new GridLayout(1, LANES.length, 16, 0));
        board.setOpaque(false);
        for (int index = 0; index < LANES.length; index++) {
            board.add(lane(index));
        }
        add(board, BorderLayout.CENTER);
        viewModel.addListener(this);
        stateChanged();
    }

    @Override
    public void addNotify() {
        super.addNotify();
        ticker.start();
    }

    @Override
    public void removeNotify() {
        ticker.stop();
        super.removeNotify();
    }

    @Override
    public void stateChanged() {
        final OrderBoardState state = viewModel.getState();
        message.setText(state.getMessage().isEmpty() ? " " : state.getMessage());
        message.setForeground(state.isError() ? Theme.TEXT_DANGER : Theme.TEXT_SECONDARY);
        timers.clear();
        for (int index = 0; index < LANES.length; index++) {
            final JPanel body = laneBodies[index];
            body.removeAll();
            int count = 0;
            for (OrderTicketRow row : viewModel.getState().getTickets()) {
                if (LANES[index][0].equals(row.getStatus())) {
                    if (count > 0) {
                        body.add(Box.createVerticalStrut(16));
                    }
                    body.add(ticket(row, LANES[index][2], index));
                    count++;
                }
            }
            if (count == 0) {
                body.add(emptyLane(index));
            }
            laneCounts[index].setText(String.valueOf(count));
            body.revalidate();
            body.repaint();
        }
    }

    private JComponent lane(int index) {
        final RoundedPanel lane = new RoundedPanel(new BorderLayout(0, 16), Theme.BG_LANE, Theme.BORDER_DEFAULT,
                Theme.RADIUS_LG);
        lane.setName("cooking.lane." + LANES[index][1]);
        lane.setBorder(BorderFactory.createEmptyBorder(16, 16, 16, 16));
        final JPanel header = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        header.setOpaque(false);
        header.setBorder(BorderFactory.createEmptyBorder(4, 4, 0, 4));
        final JLabel name = new JLabel(LANES[index][1]);
        name.setFont(Theme.semibold(16));
        name.setForeground(Theme.TEXT_PRIMARY);
        final JLabel count = new JLabel("0");
        count.setFont(Theme.semibold(16));
        count.setForeground(Theme.TEXT_SECONDARY);
        laneCounts[index] = count;
        header.add(name);
        header.add(Box.createHorizontalStrut(8));
        header.add(count);
        lane.add(header, BorderLayout.NORTH);
        final JPanel body = new ScrollablePanel(null);
        body.setLayout(new BoxLayout(body, BoxLayout.Y_AXIS));
        laneBodies[index] = body;
        lane.add(ScrollablePanel.scroll(body), BorderLayout.CENTER);
        return lane;
    }

    private static JComponent emptyLane(int index) {
        final JLabel empty = new JLabel(LANES[index][3]);
        empty.setName("cooking.empty." + LANES[index][1]);
        empty.setFont(Theme.medium(14));
        empty.setForeground(Theme.TEXT_SECONDARY);
        empty.setBorder(BorderFactory.createEmptyBorder(4, 4, 0, 4));
        empty.setAlignmentX(Component.LEFT_ALIGNMENT);
        return empty;
    }

    /** Card/Ticket: order number, elapsed time, item lines and the next action. */
    private JComponent ticket(OrderTicketRow row, String action, int lane) {
        final RoundedPanel card = new RoundedPanel(null, Theme.BG_SURFACE, null, Theme.RADIUS_LG) {
            @Override
            public Dimension getMaximumSize() {
                return new Dimension(Integer.MAX_VALUE, getPreferredSize().height);
            }
        };
        card.setName("cooking.ticket." + row.getOrderNumber());
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
        card.setBorder(BorderFactory.createEmptyBorder(16, 16, 16, 16));
        card.setAlignmentX(Component.LEFT_ALIGNMENT);

        final JPanel header = new JPanel(new BorderLayout());
        header.setOpaque(false);
        header.setAlignmentX(Component.LEFT_ALIGNMENT);
        final JLabel number = new JLabel("#" + row.getOrderNumber());
        number.setFont(Theme.medium(42));
        number.setForeground(Theme.TEXT_PRIMARY);
        final TicketTimer timer = new TicketTimer(row, lane);
        timers.add(timer);
        final JPanel timerSlot = new JPanel(new BorderLayout());
        timerSlot.setOpaque(false);
        timerSlot.setBorder(BorderFactory.createEmptyBorder(8, 0, 0, 0));
        timerSlot.add(timer.pill, BorderLayout.NORTH);
        header.add(number, BorderLayout.WEST);
        header.add(timerSlot, BorderLayout.EAST);
        header.setMaximumSize(new Dimension(Integer.MAX_VALUE, header.getPreferredSize().height));
        card.add(header);
        // Order priority (Heng): e.g. "Cook 1st", on orders that still need cooking.
        if (row.getPriorityRank() > 0) {
            final JLabel priority = new JLabel(row.getPriorityReason());
            priority.setName("cooking.priority." + row.getOrderNumber());
            priority.setFont(Theme.semibold(13));
            priority.setForeground(Theme.TEXT_ACCENT);
            priority.setAlignmentX(Component.LEFT_ALIGNMENT);
            // Full card width: at its own tight width the last letter was clipped on macOS.
            priority.setMaximumSize(new Dimension(Integer.MAX_VALUE, priority.getPreferredSize().height));
            card.add(priority);
        }
        card.add(Box.createVerticalStrut(12));
        final JPanel divider = new JPanel();
        divider.setBackground(Theme.BORDER_DEFAULT);
        divider.setAlignmentX(Component.LEFT_ALIGNMENT);
        divider.setMaximumSize(new Dimension(Integer.MAX_VALUE, 1));
        divider.setPreferredSize(new Dimension(1, 1));
        card.add(divider);
        card.add(Box.createVerticalStrut(12));
        boolean first = true;
        for (String line : row.getItemLines()) {
            if (!first) {
                card.add(Box.createVerticalStrut(10));
            }
            card.add(OrderLine.fromItemLine(line));
            first = false;
        }
        card.add(Box.createVerticalStrut(12));
        final PillButton.Style style = lane == 0 ? PillButton.Style.PRIMARY
                : lane == 1 ? PillButton.Style.ACCENT : PillButton.Style.SECONDARY;
        final PillButton button = new PillButton(action, style);
        button.setName("cooking.action." + row.getOrderNumber());
        button.setAlignmentX(Component.LEFT_ALIGNMENT);
        button.setMaximumSize(new Dimension(Integer.MAX_VALUE, 39));
        button.addActionListener(event -> advance(row));
        card.add(button);
        card.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        card.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseEntered(MouseEvent event) {
                card.setFill(Theme.BG_SURFACE_HOVER);
            }

            @Override
            public void mouseExited(MouseEvent event) {
                // Moving onto the button inside the card also counts as leaving it.
                if (!card.contains(event.getPoint())) {
                    card.setFill(Theme.BG_SURFACE);
                }
            }

            @Override
            public void mouseReleased(MouseEvent event) {
                if (card.contains(event.getPoint())) {
                    card.setFill(Theme.BG_SURFACE);
                    openDetails(row, lane);
                }
            }
        });
        return card;
    }

    private void advance(OrderTicketRow row) {
        switch (row.getStatus()) {
            case "PLACED":
                startCooking.execute(row.getOrderId());
                break;
            case "IN_PROGRESS":
                markReady.execute(row.getOrderId());
                break;
            default:
                finishOrder.execute(row.getOrderId());
                break;
        }
    }

    /** Opens the order over the board: header, the receipt, and what can still be done to it. */
    private void openDetails(OrderTicketRow row, int lane) {
        closeDetails();
        // Sized to fit the receipt, up to a height where the lines start scrolling.
        final RoundedPanel panel = new RoundedPanel(new BorderLayout(0, 16), Theme.BG_SURFACE, null, Theme.RADIUS_LG) {
            @Override
            public Dimension getPreferredSize() {
                return new Dimension(420, Math.min(560, super.getPreferredSize().height));
            }
        };
        panel.setName("cooking.details." + row.getOrderNumber());
        panel.setBorder(BorderFactory.createEmptyBorder(24, 24, 24, 24));

        final JPanel top = new JPanel(new BorderLayout(0, 16));
        top.setOpaque(false);
        final JPanel heading = new JPanel(new BorderLayout());
        heading.setOpaque(false);
        final JLabel number = new JLabel("Order #" + row.getOrderNumber());
        number.setFont(Theme.bold(28));
        number.setForeground(Theme.TEXT_PRIMARY);
        final JLabel status = new JLabel(LANES[lane][1] + " · " + elapsed(row));
        status.setName("cooking.details.status");
        status.setFont(Theme.semibold(15));
        status.setForeground(Theme.TEXT_SECONDARY);
        heading.add(number, BorderLayout.WEST);
        heading.add(status, BorderLayout.EAST);
        detailsTick = () -> status.setText(LANES[lane][1] + " · " + elapsed(row));
        top.add(heading, BorderLayout.NORTH);
        top.add(divider(), BorderLayout.SOUTH);
        panel.add(top, BorderLayout.NORTH);

        final JPanel lines = new ScrollablePanel(null);
        lines.setLayout(new BoxLayout(lines, BoxLayout.Y_AXIS));
        long total = 0;
        for (TicketLine line : row.getLines()) {
            final long lineTotal = line.getUnitPriceCents() * line.getQuantity();
            total += lineTotal;
            if (lines.getComponentCount() > 0) {
                lines.add(Box.createVerticalStrut(14));
            }
            lines.add(new OrderLine(line.getQuantity(), line.getName(), line.getNote(), NewOrderView.money(lineTotal)));
        }
        if (row.getLines().isEmpty()) {
            for (String line : row.getItemLines()) {
                lines.add(OrderLine.fromItemLine(line));
            }
        }
        panel.add(ScrollablePanel.scroll(lines), BorderLayout.CENTER);

        final JPanel footer = new JPanel(new BorderLayout(0, 16));
        footer.setOpaque(false);
        final JPanel totals = new JPanel(new BorderLayout(0, 14));
        totals.setOpaque(false);
        totals.add(divider(), BorderLayout.NORTH);
        final JPanel totalRow = new JPanel(new BorderLayout());
        totalRow.setOpaque(false);
        final JLabel totalLabel = new JLabel("Total");
        totalLabel.setFont(Theme.bold(18));
        totalLabel.setForeground(Theme.TEXT_PRIMARY);
        final JLabel totalAmount = new JLabel(row.getLines().isEmpty() ? "" : NewOrderView.money(total));
        totalAmount.setName("cooking.details.total");
        totalAmount.setFont(Theme.bold(22));
        totalAmount.setForeground(Theme.TEXT_PRIMARY);
        totalRow.add(totalLabel, BorderLayout.WEST);
        totalRow.add(totalAmount, BorderLayout.EAST);
        totals.add(totalRow, BorderLayout.CENTER);
        footer.add(totals, BorderLayout.NORTH);
        final JPanel buttons = new JPanel(new GridLayout(1, 0, 12, 0));
        buttons.setOpaque(false);
        footer.add(buttons, BorderLayout.SOUTH);
        if (lane < 2) {
            showActions(buttons, row);
        }
        else {
            final PillButton close = new PillButton("Close", PillButton.Style.SECONDARY, 48);
            close.setName("cooking.close." + row.getOrderNumber());
            close.addActionListener(event -> closeDetails());
            buttons.add(close);
        }
        panel.add(footer, BorderLayout.SOUTH);
        details = Overlay.modal(this, panel);
    }

    /** Cancel and Edit, for orders that haven't been marked ready yet. */
    private void showActions(JPanel buttons, OrderTicketRow row) {
        buttons.removeAll();
        final PillButton cancel = new PillButton("Cancel order", PillButton.Style.DANGER, 48);
        cancel.setName("cooking.cancel." + row.getOrderNumber());
        cancel.addActionListener(event -> {
            if (cancelConfirmation != null) {
                if (cancelConfirmation.test("order #" + row.getOrderNumber())) {
                    cancel(row);
                }
            }
            else {
                showCancelConfirmation(buttons, row);
            }
        });
        final PillButton edit = new PillButton("Edit order", PillButton.Style.PRIMARY, 48);
        edit.setName("cooking.edit." + row.getOrderNumber());
        edit.addActionListener(event -> {
            closeDetails();
            editOrder.accept(row);
        });
        buttons.add(cancel);
        buttons.add(edit);
        buttons.revalidate();
        buttons.repaint();
    }

    /** Asks inside the order, instead of a separate dialog: Keep order or Yes, cancel. */
    private void showCancelConfirmation(JPanel buttons, OrderTicketRow row) {
        buttons.removeAll();
        final PillButton keep = new PillButton("Keep order", PillButton.Style.SECONDARY, 48);
        keep.setName("cooking.keep." + row.getOrderNumber());
        keep.addActionListener(event -> showActions(buttons, row));
        final PillButton confirm = new PillButton("Yes, cancel it", PillButton.Style.DANGER, 48);
        confirm.setName("cooking.confirmCancel." + row.getOrderNumber());
        confirm.setToolTipText("A cancelled order won't count as a sale.");
        confirm.addActionListener(event -> cancel(row));
        buttons.add(keep);
        buttons.add(confirm);
        buttons.revalidate();
        buttons.repaint();
    }

    private void cancel(OrderTicketRow row) {
        closeDetails();
        cancelOrder.execute(row.getOrderId());
    }

    private void closeDetails() {
        if (details != null) {
            details.close();
            details = null;
        }
        detailsTick = null;
    }

    private static JComponent divider() {
        final JPanel line = new JPanel();
        line.setBackground(Theme.BORDER_DEFAULT);
        line.setPreferredSize(new Dimension(1, 1));
        return line;
    }

    /** Updates every ticket's timer; the Swing timer calls this once a second. */
    public void refreshTimers() {
        for (TicketTimer timer : timers) {
            timer.update();
        }
        if (detailsTick != null) {
            detailsTick.run();
        }
    }

    private String elapsed(OrderTicketRow row) {
        return clockText(elapsedSeconds(row));
    }

    private long elapsedSeconds(OrderTicketRow row) {
        return Math.max(0, Duration.between(row.getCreatedAt(), clock.instant()).getSeconds());
    }

    /** "4:07", or "1:02:03" past an hour. */
    static String clockText(long seconds) {
        final long hours = seconds / 3600;
        final long minutes = seconds / 60 % 60;
        final long secs = seconds % 60;
        return hours > 0 ? String.format("%d:%02d:%02d", hours, minutes, secs)
                : String.format("%d:%02d", minutes, secs);
    }

    /**
     * The elapsed-time pill on a ticket. Green while under the order's prep time, yellow
     * once over, red from two minutes over. Grey for ready orders (they're done) and for
     * orders whose items have no prep time set.
     */
    private final class TicketTimer {
        private static final long GRACE_SECONDS = 120;
        private final OrderTicketRow row;
        private final int lane;
        private final RoundedPanel pill = new RoundedPanel(new BorderLayout(), Theme.BG_SUBTLE, null,
                Theme.RADIUS_FULL);
        private final JLabel text = new JLabel();

        TicketTimer(OrderTicketRow row, int lane) {
            this.row = row;
            this.lane = lane;
            pill.setBorder(BorderFactory.createEmptyBorder(4, 10, 4, 10));
            text.setName("cooking.timer." + row.getOrderNumber());
            text.setFont(Theme.semibold(15));
            pill.add(text, BorderLayout.CENTER);
            update();
        }

        void update() {
            final long seconds = elapsedSeconds(row);
            text.setText(clockText(seconds));
            final long target = lane < 2 ? targetMinutes.applyAsInt(row) * 60L : 0;
            final String state;
            if (target <= 0) {
                state = "neutral";
                pill.setFill(Theme.BG_SUBTLE);
                text.setForeground(Theme.TEXT_SECONDARY);
            }
            else if (seconds < target) {
                state = "on-time";
                pill.setFill(Theme.BG_SUCCESS_SUBTLE);
                text.setForeground(Theme.TEXT_SUCCESS);
            }
            else if (seconds < target + GRACE_SECONDS) {
                state = "late";
                pill.setFill(Theme.BG_WARNING_SUBTLE);
                text.setForeground(Theme.TEXT_WARNING);
            }
            else {
                state = "very-late";
                pill.setFill(Theme.BG_DANGER_SUBTLE);
                text.setForeground(Theme.TEXT_DANGER);
            }
            text.putClientProperty("timer.state", state);
        }
    }
}
