package view.ordering;

import interface_adapter.ordering.cancel_order.CancelOrderController;
import interface_adapter.ordering.finish_order.FinishOrderController;
import interface_adapter.ordering.mark_ready.MarkReadyController;
import interface_adapter.ordering.order_board.OrderBoardState;
import interface_adapter.ordering.order_board.OrderBoardViewModel;
import interface_adapter.ordering.order_board.OrderBoardViewModelListener;
import interface_adapter.ordering.order_board.OrderTicketRow;
import interface_adapter.ordering.start_cooking.StartCookingController;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.time.Clock;
import java.time.Duration;
import java.util.Objects;
import java.util.function.Consumer;
import java.util.function.Predicate;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.Timer;
import view.theme.PillButton;
import view.theme.RoundedPanel;
import view.theme.ScrollablePanel;
import view.theme.Theme;

/**
 * The Figma "v2 / Cooking" board: New, In progress and Ready lanes of ticket
 * cards. It redraws whenever the shared order board changes, and once a minute
 * so the elapsed times stay current. New and in-progress tickets can also be
 * edited (on the New order tab) or cancelled.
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
    private final Timer ticker = new Timer(30_000, event -> stateChanged());

    /**
     * @param editOrder          opens a ticket's order for editing
     * @param cancelConfirmation asks before cancelling, given the order's label; {@code null} shows a dialog
     */
    public CookingBoardView(OrderBoardViewModel viewModel, StartCookingController startCooking,
                            MarkReadyController markReady, FinishOrderController finishOrder,
                            CancelOrderController cancelOrder, Consumer<OrderTicketRow> editOrder,
                            Predicate<String> cancelConfirmation, Clock clock) {
        super(new BorderLayout(0, 20));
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
        final JLabel elapsed = new JLabel(elapsed(row));
        elapsed.setFont(Theme.semibold(16));
        elapsed.setForeground(Theme.TEXT_SECONDARY);
        elapsed.setVerticalAlignment(JLabel.TOP);
        elapsed.setBorder(BorderFactory.createEmptyBorder(6, 0, 0, 0));
        header.add(number, BorderLayout.WEST);
        header.add(elapsed, BorderLayout.EAST);
        header.setMaximumSize(new Dimension(Integer.MAX_VALUE, header.getPreferredSize().height));
        card.add(header);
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
        if (lane < 2) {
            card.add(Box.createVerticalStrut(8));
            card.add(secondaryActions(row));
        }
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

    /** Edit and Cancel, for orders that haven't been marked ready yet. */
    private JComponent secondaryActions(OrderTicketRow row) {
        final JPanel actions = new JPanel(new GridLayout(1, 2, 8, 0));
        actions.setOpaque(false);
        actions.setAlignmentX(Component.LEFT_ALIGNMENT);
        actions.setMaximumSize(new Dimension(Integer.MAX_VALUE, 36));
        final PillButton edit = new PillButton("Edit", PillButton.Style.SECONDARY, 36);
        edit.setName("cooking.edit." + row.getOrderNumber());
        edit.addActionListener(event -> editOrder.accept(row));
        final PillButton cancel = new PillButton("Cancel", PillButton.Style.DANGER, 36);
        cancel.setName("cooking.cancel." + row.getOrderNumber());
        cancel.addActionListener(event -> {
            if (confirmCancel("order #" + row.getOrderNumber())) {
                cancelOrder.execute(row.getOrderId());
            }
        });
        actions.add(edit);
        actions.add(cancel);
        return actions;
    }

    private boolean confirmCancel(String label) {
        if (cancelConfirmation != null) {
            return cancelConfirmation.test(label);
        }
        return JOptionPane.showConfirmDialog(this, "Cancel " + label + "? It won't count as a sale.",
                "Cancel order", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE) == JOptionPane.YES_OPTION;
    }

    private String elapsed(OrderTicketRow row) {
        final long minutes = Math.max(0, Duration.between(row.getCreatedAt(), clock.instant()).toMinutes());
        return minutes + " min";
    }
}
