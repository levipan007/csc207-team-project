package view.ordering;

import interface_adapter.ordering.OrderLineInput;
import interface_adapter.ordering.edit_order.EditOrderController;
import interface_adapter.ordering.new_order.MenuOption;
import interface_adapter.ordering.new_order.NewOrderState;
import interface_adapter.ordering.new_order.NewOrderViewModel;
import interface_adapter.ordering.new_order.NewOrderViewModelListener;
import interface_adapter.ordering.order_board.OrderTicketRow;
import interface_adapter.ordering.order_board.TicketLine;
import interface_adapter.ordering.place_order.PlaceOrderController;
import interface_adapter.ordering.view_order_menu.ViewOrderMenuController;
import java.awt.BasicStroke;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.Shape;
import java.awt.event.FocusAdapter;
import java.awt.event.FocusEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.math.BigDecimal;
import java.text.NumberFormat;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.ButtonGroup;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import view.theme.Chip;
import view.theme.PillButton;
import view.theme.ResponsiveGridLayout;
import view.theme.RoundedPanel;
import view.theme.ScrollablePanel;
import view.theme.Theme;

/**
 * The Figma "v2 / New order" screen. The driver only touches the grid: a tap adds
 * an item, and the stepper on the card changes its quantity. In the order panel
 * on the right, each line can get a note ("No onions"), which is sent with the
 * order and shown on the cooking ticket.
 *
 * <p>The same screen edits an open order: {@link #startEditing} loads its lines
 * into the cart, and Place order becomes Save changes.
 */
public final class NewOrderView extends JPanel implements NewOrderViewModelListener {
    private static final String ALL = "All";
    private static final int STEPPER_OVERHANG = 20;

    private final NewOrderViewModel viewModel;
    private final PlaceOrderController placeController;
    private final EditOrderController editController;
    private final ViewOrderMenuController menuController;
    private final Map<String, MenuOption> options = new LinkedHashMap<>();
    /** Items in the cart that are no longer on the menu, kept while editing an order that has them. */
    private final Map<String, MenuOption> offMenu = new LinkedHashMap<>();
    private final Map<String, Integer> cart = new LinkedHashMap<>();
    private final Map<String, String> notes = new LinkedHashMap<>();
    private final JPanel chips = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
    private final JPanel grid = new ScrollablePanel(new ResponsiveGridLayout(160, 16, 0));
    private final MenuImages images = new MenuImages(grid::repaint);
    private final JPanel lines = new ScrollablePanel(null);
    private final JLabel orderTitle = new JLabel();
    private final JLabel message = new JLabel(" ");
    private final JLabel total = new JLabel();
    private final PillButton placeOrder = new PillButton("Place order", PillButton.Style.PRIMARY, 56);
    private final PillButton cancel = new PillButton("Cancel", PillButton.Style.DANGER, 56);
    private String category = ALL;
    /** The menu the grid was last drawn from, or null before the first draw. */
    private List<String> shownOptions;
    private int seenPlacedCount;
    private String editingOrderId;
    /** The item whose note is being typed, or null. */
    private String noteEditing;
    private int editingOrderNumber;

    public NewOrderView(NewOrderViewModel viewModel, PlaceOrderController placeController,
                        EditOrderController editController, ViewOrderMenuController menuController) {
        super(new BorderLayout(24, 0));
        this.viewModel = Objects.requireNonNull(viewModel);
        this.placeController = Objects.requireNonNull(placeController);
        this.editController = Objects.requireNonNull(editController);
        this.menuController = Objects.requireNonNull(menuController);
        setBackground(Theme.BG_CANVAS);
        setBorder(BorderFactory.createEmptyBorder(24, 24, 24, 24));
        add(buildPicker(), BorderLayout.CENTER);
        add(buildOrderPanel(), BorderLayout.EAST);
        seenPlacedCount = viewModel.getState().getPlacedCount();
        viewModel.addListener(this);
        stateChanged();
    }

    /** Reloads the menu, so items sold out or added on the Menu tab show up. */
    public void refresh() {
        menuController.execute();
    }

    /** Loads an open order into the cart; Save changes then replaces its lines. */
    public void startEditing(OrderTicketRow ticket) {
        cart.clear();
        notes.clear();
        offMenu.clear();
        for (TicketLine line : ticket.getLines()) {
            if (!options.containsKey(line.getMenuItemId())) {
                offMenu.put(line.getMenuItemId(), new MenuOption(line.getMenuItemId(), line.getName(),
                        line.getUnitPriceCents(), "", true));
            }
            cart.merge(line.getMenuItemId(), line.getQuantity(), Integer::sum);
            if (!line.getNote().isEmpty()) {
                notes.putIfAbsent(line.getMenuItemId(), line.getNote());
            }
        }
        editingOrderId = ticket.getOrderId();
        editingOrderNumber = ticket.getOrderNumber();
        showMessage("", false);
        render();
    }

    /** True while an existing order is loaded for editing. */
    public boolean isEditing() {
        return editingOrderId != null;
    }

    @Override
    public void stateChanged() {
        final NewOrderState state = viewModel.getState();
        options.clear();
        for (MenuOption option : state.getOptions()) {
            options.put(option.getId(), option);
        }
        final List<String> keys = optionKeys(options.values());
        boolean gridChanged = !keys.equals(shownOptions);
        shownOptions = keys;
        if (state.getPlacedCount() != seenPlacedCount) {
            seenPlacedCount = state.getPlacedCount();
            clearCart();
            gridChanged = true;
        }
        showMessage(state.getMessage(), state.isError());
        // Loading the open orders only changes the order number, so the menu grid is
        // only rebuilt when the menu or the cart actually changed.
        if (gridChanged) {
            rebuildChips();
            renderGrid();
        }
        renderOrder();
    }

    private static List<String> optionKeys(Iterable<MenuOption> values) {
        final List<String> keys = new ArrayList<>();
        for (MenuOption option : values) {
            keys.add(option.getId() + "|" + option.getName() + "|" + option.getPriceCents() + "|"
                    + option.getCategory() + "|" + option.isAvailable() + "|" + option.getImageReference());
        }
        return keys;
    }

    private JPanel buildPicker() {
        final JPanel picker = new JPanel(new BorderLayout(0, 0));
        picker.setOpaque(false);
        final JPanel header = new JPanel();
        header.setOpaque(false);
        header.setLayout(new BoxLayout(header, BoxLayout.Y_AXIS));
        final JLabel title = new JLabel("New order");
        title.setFont(Theme.bold(22));
        title.setForeground(Theme.TEXT_PRIMARY);
        title.setAlignmentX(LEFT_ALIGNMENT);
        header.add(title);
        header.add(Box.createVerticalStrut(16));
        chips.setOpaque(false);
        chips.setAlignmentX(LEFT_ALIGNMENT);
        header.add(chips);
        picker.add(header, BorderLayout.NORTH);
        grid.setName("order.grid");
        grid.setBorder(BorderFactory.createEmptyBorder(0, 0, 16, 0));
        picker.add(ScrollablePanel.scroll(grid), BorderLayout.CENTER);
        return picker;
    }

    private void rebuildChips() {
        final Set<String> names = categories();
        if (!names.contains(category)) {
            category = ALL;
        }
        chips.removeAll();
        final ButtonGroup group = new ButtonGroup();
        for (String name : names) {
            final Chip chip = new Chip(name);
            chip.setName("order.category." + name);
            chip.setSelected(name.equals(category));
            chip.addActionListener(event -> {
                category = name;
                render();
            });
            group.add(chip);
            if (chips.getComponentCount() > 0) {
                chips.add(Box.createHorizontalStrut(8));
            }
            chips.add(chip);
        }
        chips.revalidate();
        chips.repaint();
    }

    private JPanel buildOrderPanel() {
        final RoundedPanel panel = new RoundedPanel(new BorderLayout(0, 14), Theme.BG_SURFACE,
                Theme.BORDER_DEFAULT, Theme.RADIUS_LG);
        panel.setName("order.panel");
        panel.setBorder(BorderFactory.createEmptyBorder(20, 20, 20, 20));
        panel.setPreferredSize(new Dimension(380, 0));

        final JPanel top = new JPanel(new BorderLayout(0, 14));
        top.setOpaque(false);
        orderTitle.setFont(Theme.bold(32));
        orderTitle.setForeground(Theme.TEXT_PRIMARY);
        orderTitle.setName("order.title");
        top.add(orderTitle, BorderLayout.NORTH);
        top.add(divider(), BorderLayout.SOUTH);
        panel.add(top, BorderLayout.NORTH);

        lines.setLayout(new BoxLayout(lines, BoxLayout.Y_AXIS));
        lines.setName("order.lines");
        panel.add(ScrollablePanel.scroll(lines), BorderLayout.CENTER);

        final JPanel footer = new JPanel(new BorderLayout(0, 14));
        footer.setOpaque(false);
        final JPanel above = new JPanel(new BorderLayout(0, 10));
        above.setOpaque(false);
        message.setName("order.message");
        message.setFont(Theme.medium(14));
        above.add(message, BorderLayout.NORTH);
        above.add(divider(), BorderLayout.SOUTH);
        footer.add(above, BorderLayout.NORTH);
        final JPanel totalRow = new JPanel(new BorderLayout());
        totalRow.setOpaque(false);
        final JLabel totalLabel = new JLabel("Total");
        totalLabel.setFont(Theme.bold(18));
        totalLabel.setForeground(Theme.TEXT_PRIMARY);
        total.setFont(Theme.bold(22));
        total.setForeground(Theme.TEXT_PRIMARY);
        total.setName("order.total");
        totalRow.add(totalLabel, BorderLayout.WEST);
        totalRow.add(total, BorderLayout.EAST);
        footer.add(totalRow, BorderLayout.CENTER);
        final JPanel buttons = new JPanel(new BorderLayout(12, 0));
        buttons.setOpaque(false);
        cancel.setName("order.cancel");
        cancel.setPreferredSize(new Dimension(96, 56));
        cancel.addActionListener(event -> {
            clearCart();
            showMessage("", false);
            render();
        });
        placeOrder.setName("order.place");
        placeOrder.addActionListener(event -> submit());
        buttons.add(cancel, BorderLayout.WEST);
        buttons.add(placeOrder, BorderLayout.CENTER);
        footer.add(buttons, BorderLayout.SOUTH);
        panel.add(footer, BorderLayout.SOUTH);
        return panel;
    }

    private void submit() {
        final List<OrderLineInput> input = new ArrayList<>();
        for (Map.Entry<String, Integer> entry : cart.entrySet()) {
            input.add(new OrderLineInput(entry.getKey(), entry.getValue(), notes.get(entry.getKey())));
        }
        if (isEditing()) {
            editController.execute(editingOrderId, input);
        }
        else {
            placeController.execute(input);
        }
    }

    private void clearCart() {
        cart.clear();
        notes.clear();
        offMenu.clear();
        noteEditing = null;
        editingOrderId = null;
        editingOrderNumber = 0;
    }

    private void change(MenuOption option, int delta) {
        showMessage("", false);
        final int quantity = cart.getOrDefault(option.getId(), 0) + delta;
        if (quantity <= 0) {
            cart.remove(option.getId());
            notes.remove(option.getId());
            if (option.getId().equals(noteEditing)) {
                noteEditing = null;
            }
        }
        else {
            cart.put(option.getId(), quantity);
        }
        render();
    }

    private MenuOption lookup(String itemId) {
        final MenuOption option = options.get(itemId);
        return option != null ? option : offMenu.get(itemId);
    }

    private void render() {
        renderGrid();
        renderOrder();
    }

    private void renderGrid() {
        grid.removeAll();
        for (MenuOption option : options.values()) {
            if (ALL.equals(category) || option.getCategory().equals(category)) {
                grid.add(new Cell(option, cart.getOrDefault(option.getId(), 0)));
            }
        }
        if (options.isEmpty()) {
            final JLabel empty = new JLabel("Add items on the Menu tab to start taking orders.");
            empty.setFont(Theme.medium(14));
            empty.setForeground(Theme.TEXT_SECONDARY);
            grid.add(empty);
        }
        grid.revalidate();
        grid.repaint();
    }

    private void renderOrder() {
        lines.removeAll();
        long sum = 0;
        for (Map.Entry<String, Integer> entry : cart.entrySet()) {
            final MenuOption option = lookup(entry.getKey());
            if (option == null) {
                continue;
            }
            final long lineTotal = option.getPriceCents() * entry.getValue();
            sum += lineTotal;
            if (lines.getComponentCount() > 0) {
                lines.add(Box.createVerticalStrut(14));
            }
            lines.add(cartLine(entry.getKey(), option, entry.getValue(), lineTotal));
        }
        if (cart.isEmpty()) {
            final JLabel empty = new JLabel("Tap an item to add it");
            empty.setFont(Theme.medium(14));
            empty.setForeground(Theme.TEXT_SECONDARY);
            empty.setAlignmentX(LEFT_ALIGNMENT);
            lines.add(empty);
        }
        lines.revalidate();
        lines.repaint();
        if (isEditing()) {
            orderTitle.setText("Edit order #" + editingOrderNumber);
            placeOrder.setText("Save changes");
            cancel.setText("Discard");
        }
        else {
            final int next = viewModel.getState().getNextOrderNumber();
            orderTitle.setText(next > 0 ? "Order #" + next : "New order");
            placeOrder.setText("Place order");
            cancel.setText("Cancel");
        }
        total.setText(money(sum));
        placeOrder.setEnabled(!cart.isEmpty());
        cancel.setEnabled(!cart.isEmpty() || isEditing());
    }

    /** A cart line, with an "Add note" link under it that opens a one-line note field. */
    private JComponent cartLine(String itemId, MenuOption option, int quantity, long lineTotal) {
        final JPanel line = new JPanel() {
            @Override
            public Dimension getMaximumSize() {
                return new Dimension(Integer.MAX_VALUE, getPreferredSize().height);
            }
        };
        line.setOpaque(false);
        line.setLayout(new BoxLayout(line, BoxLayout.Y_AXIS));
        line.setAlignmentX(LEFT_ALIGNMENT);
        final String note = notes.get(itemId);
        if (itemId.equals(noteEditing)) {
            line.add(new OrderLine(quantity, option.getName(), null, money(lineTotal)));
            line.add(Box.createVerticalStrut(6));
            line.add(noteField(itemId, option, note));
        }
        else {
            line.add(new OrderLine(quantity, option.getName(), note, money(lineTotal)));
            line.add(noteLink(itemId, option, note));
        }
        return line;
    }

    private JComponent noteLink(String itemId, MenuOption option, String note) {
        final JButton link = new JButton(note == null ? "Add note" : "Edit note");
        link.setName("order.addNote." + option.getName());
        link.setFont(Theme.medium(13));
        link.setForeground(Theme.TEXT_ACCENT);
        link.setContentAreaFilled(false);
        link.setFocusPainted(false);
        link.setBorderPainted(false);
        // Lines up with the item name, past the quantity column.
        link.setBorder(BorderFactory.createEmptyBorder(4, 34, 0, 0));
        link.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        link.setAlignmentX(LEFT_ALIGNMENT);
        link.addActionListener(event -> {
            noteEditing = itemId;
            render();
        });
        return link;
    }

    /** Enter or clicking away saves the note. An empty note removes it. */
    private JComponent noteField(String itemId, MenuOption option, String note) {
        final JTextField field = new JTextField(note == null ? "" : note);
        field.setName("order.note." + option.getName());
        field.setFont(Theme.regular(13));
        field.setForeground(Theme.TEXT_PRIMARY);
        field.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(Theme.BORDER_DEFAULT), BorderFactory.createEmptyBorder(4, 8, 4, 8)));
        field.setAlignmentX(Component.LEFT_ALIGNMENT);
        field.setMaximumSize(new Dimension(Integer.MAX_VALUE, field.getPreferredSize().height));
        field.addActionListener(event -> saveNote(itemId, field.getText()));
        field.addFocusListener(new FocusAdapter() {
            @Override
            public void focusLost(FocusEvent event) {
                saveNote(itemId, field.getText());
            }
        });
        SwingUtilities.invokeLater(field::requestFocusInWindow);
        return field;
    }

    private void saveNote(String itemId, String text) {
        if (!itemId.equals(noteEditing)) {
            return;
        }
        noteEditing = null;
        final String note = text == null ? "" : text.trim();
        if (note.isEmpty()) {
            notes.remove(itemId);
        }
        else {
            notes.put(itemId, note);
        }
        render();
    }

    private void showMessage(String text, boolean error) {
        message.setText(text == null || text.isEmpty() ? " " : text);
        message.setForeground(error ? Theme.TEXT_DANGER : Theme.TEXT_SECONDARY);
    }

    private Set<String> categories() {
        final Set<String> result = new LinkedHashSet<>();
        result.add(ALL);
        for (MenuOption option : options.values()) {
            result.add(option.getCategory());
        }
        return result;
    }

    private static JComponent divider() {
        final JPanel line = new JPanel();
        line.setBackground(Theme.BORDER_DEFAULT);
        line.setPreferredSize(new Dimension(1, 1));
        return line;
    }

    static String money(long cents) {
        return NumberFormat.getCurrencyInstance(Locale.CANADA).format(BigDecimal.valueOf(cents, 2));
    }

    /** One grid cell: the card, plus room above it for the stepper to overhang the card's top edge. */
    private final class Cell extends JPanel {
        private final MenuCard card;
        private final Stepper stepper;

        Cell(MenuOption option, int quantity) {
            super(null);
            setOpaque(false);
            setName("order.item." + option.getName());
            stepper = quantity > 0 ? new Stepper(option, quantity) : null;
            if (stepper != null) {
                add(stepper);
            }
            card = new MenuCard(option, quantity > 0, images);
            add(card);
            if (option.isAvailable()) {
                card.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
                card.addMouseListener(new MouseAdapter() {
                    @Override
                    public void mouseClicked(MouseEvent event) {
                        change(option, 1);
                    }
                });
            }
        }

        @Override
        public Dimension getPreferredSize() {
            return new Dimension(160, STEPPER_OVERHANG + 162);
        }

        @Override
        public void doLayout() {
            card.setBounds(0, STEPPER_OVERHANG, getWidth(), getHeight() - STEPPER_OVERHANG);
            if (stepper != null) {
                stepper.setBounds((getWidth() - 104) / 2, 0, 104, 40);
            }
        }
    }

    /** Card/Menu item in its Default, Sold out and In order states, with the item's picture on top. */
    private static final class MenuCard extends JPanel {
        private static final int IMAGE_HEIGHT = 104;
        private final MenuOption option;
        private final boolean inOrder;
        private final MenuImages images;

        MenuCard(MenuOption option, boolean inOrder, MenuImages images) {
            this.option = option;
            this.inOrder = inOrder;
            this.images = images;
            setOpaque(false);
            getAccessibleContext().setAccessibleName(option.getName());
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            final Graphics2D g = (Graphics2D) graphics.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            if (!option.isAvailable()) {
                g.setComposite(java.awt.AlphaComposite.getInstance(java.awt.AlphaComposite.SRC_OVER, 0.5f));
            }
            final int w = getWidth();
            final int h = getHeight();
            final int arc = Theme.RADIUS_LG * 2;
            final Shape shape = new RoundRectangle2D.Float(0, 0, w, h, arc, arc);
            g.setColor(Theme.BG_SURFACE);
            g.fill(shape);
            final Shape oldClip = g.getClip();
            g.clip(shape);
            g.setColor(Theme.BG_PLACEHOLDER);
            g.fillRect(0, 0, w, IMAGE_HEIGHT);
            final BufferedImage picture = images.get(option.getImageReference());
            if (picture != null) {
                // Cover the image area: scale to fill it, then crop the overflow evenly.
                final double scale = Math.max((double) w / picture.getWidth(),
                        (double) IMAGE_HEIGHT / picture.getHeight());
                final int drawWidth = (int) Math.ceil(picture.getWidth() * scale);
                final int drawHeight = (int) Math.ceil(picture.getHeight() * scale);
                g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
                g.clip(new Rectangle(0, 0, w, IMAGE_HEIGHT));
                g.drawImage(picture, (w - drawWidth) / 2, (IMAGE_HEIGHT - drawHeight) / 2, drawWidth, drawHeight,
                        null);
            }
            g.setClip(oldClip);

            g.setFont(Theme.semibold(14));
            g.setColor(Theme.TEXT_PRIMARY);
            final FontMetrics nameMetrics = g.getFontMetrics();
            int y = IMAGE_HEIGHT + 8 + nameMetrics.getAscent();
            g.drawString(clip(option.getName(), nameMetrics, w - 20), 10, y);
            g.setFont(Theme.regular(13));
            g.setColor(Theme.TEXT_SECONDARY);
            y += nameMetrics.getDescent() + 2 + g.getFontMetrics().getAscent();
            g.drawString(option.isAvailable() ? money(option.getPriceCents()) : "Sold out", 10, y);

            if (inOrder) {
                g.setColor(Theme.BORDER_ACCENT);
                g.setStroke(new BasicStroke(3f));
                g.draw(new RoundRectangle2D.Float(1.5f, 1.5f, w - 3f, h - 3f, arc - 3, arc - 3));
            }
            else {
                g.setColor(Theme.BORDER_DEFAULT);
                g.setStroke(new BasicStroke(1f));
                g.draw(new RoundRectangle2D.Float(0.5f, 0.5f, w - 1f, h - 1f, arc - 1, arc - 1));
            }
            g.dispose();
        }

        private static String clip(String text, FontMetrics metrics, int width) {
            if (metrics.stringWidth(text) <= width) {
                return text;
            }
            String result = text;
            while (result.length() > 1 && metrics.stringWidth(result + "…") > width) {
                result = result.substring(0, result.length() - 1);
            }
            return result + "…";
        }
    }

    /** The Figma Stepper: minus, count, plus on an accent pill. */
    private final class Stepper extends JComponent {
        private final int quantity;

        Stepper(MenuOption option, int quantity) {
            this.quantity = quantity;
            setName("order.stepper." + option.getName());
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            addMouseListener(new MouseAdapter() {
                @Override
                public void mouseClicked(MouseEvent event) {
                    if (event.getX() < 36) {
                        change(option, -1);
                    }
                    else if (event.getX() > getWidth() - 36) {
                        change(option, 1);
                    }
                }
            });
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            final Graphics2D g = (Graphics2D) graphics.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            final int w = getWidth();
            final int h = getHeight();
            g.setColor(Theme.BG_ACCENT);
            g.fillRoundRect(0, 0, w, h, h, h);
            g.setColor(Theme.TEXT_ON_FILL);
            g.setStroke(new BasicStroke(2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            final int cy = h / 2;
            final int minusX = 4 + 16;
            final int plusX = w - 4 - 16;
            g.drawLine(minusX - 4, cy, minusX + 4, cy);
            g.drawLine(plusX - 4, cy, plusX + 4, cy);
            g.drawLine(plusX, cy - 4, plusX, cy + 4);
            g.setFont(Theme.semibold(16));
            final FontMetrics metrics = g.getFontMetrics();
            final String text = String.valueOf(quantity);
            g.drawString(text, (w - metrics.stringWidth(text)) / 2, (h - metrics.getHeight()) / 2
                    + metrics.getAscent());
            g.dispose();
        }
    }
}
