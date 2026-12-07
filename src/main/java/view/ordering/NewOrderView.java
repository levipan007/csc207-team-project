package view.ordering;

import interface_adapter.ordering.new_order.MenuOption;
import interface_adapter.ordering.preview.PreviewOrderingController;
import java.awt.BasicStroke;
import java.awt.BorderLayout;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.Shape;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.RoundRectangle2D;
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
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import view.theme.Chip;
import view.theme.PillButton;
import view.theme.ResponsiveGridLayout;
import view.theme.RoundedPanel;
import view.theme.ScrollablePanel;
import view.theme.Theme;

/**
 * The Figma "v2 / New order" screen. The driver only touches the grid: a tap adds
 * an item, and the stepper on the card changes its quantity. The order panel on
 * the right is read-only apart from Cancel and Place order.
 */
public final class NewOrderView extends JPanel {
    private static final String ALL = "All";
    private static final int STEPPER_OVERHANG = 20;

    private final List<MenuOption> options;
    private final PreviewOrderingController controller;
    private final Map<MenuOption, Integer> cart = new LinkedHashMap<>();
    private final JPanel grid = new ScrollablePanel(new ResponsiveGridLayout(160, 16, 0));
    private final JPanel lines = new ScrollablePanel(null);
    private final JLabel orderTitle = new JLabel();
    private final JLabel total = new JLabel();
    private final PillButton placeOrder = new PillButton("Place order", PillButton.Style.PRIMARY, 56);
    private final PillButton cancel = new PillButton("Cancel", PillButton.Style.DANGER, 56);
    private String category = ALL;

    public NewOrderView(List<MenuOption> options, PreviewOrderingController controller) {
        super(new BorderLayout(24, 0));
        this.options = new ArrayList<>(options);
        this.controller = Objects.requireNonNull(controller);
        setBackground(Theme.BG_CANVAS);
        setBorder(BorderFactory.createEmptyBorder(24, 24, 24, 24));
        add(buildPicker(), BorderLayout.CENTER);
        add(buildOrderPanel(), BorderLayout.EAST);
        render();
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
        final JPanel chips = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        chips.setOpaque(false);
        chips.setAlignmentX(LEFT_ALIGNMENT);
        final ButtonGroup group = new ButtonGroup();
        for (String name : categories()) {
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
        header.add(chips);
        picker.add(header, BorderLayout.NORTH);
        grid.setName("order.grid");
        grid.setBorder(BorderFactory.createEmptyBorder(0, 0, 16, 0));
        picker.add(ScrollablePanel.scroll(grid), BorderLayout.CENTER);
        return picker;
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
        top.add(orderTitle, BorderLayout.NORTH);
        top.add(divider(), BorderLayout.SOUTH);
        panel.add(top, BorderLayout.NORTH);

        lines.setLayout(new BoxLayout(lines, BoxLayout.Y_AXIS));
        lines.setName("order.lines");
        panel.add(ScrollablePanel.scroll(lines), BorderLayout.CENTER);

        final JPanel footer = new JPanel(new BorderLayout(0, 14));
        footer.setOpaque(false);
        footer.add(divider(), BorderLayout.NORTH);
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
        cancel.setPreferredSize(new Dimension(88, 56));
        cancel.addActionListener(event -> {
            cart.clear();
            render();
        });
        placeOrder.setName("order.place");
        placeOrder.addActionListener(event -> place());
        buttons.add(cancel, BorderLayout.WEST);
        buttons.add(placeOrder, BorderLayout.CENTER);
        footer.add(buttons, BorderLayout.SOUTH);
        panel.add(footer, BorderLayout.SOUTH);
        return panel;
    }

    private void place() {
        final List<String> itemLines = new ArrayList<>();
        for (Map.Entry<MenuOption, Integer> entry : cart.entrySet()) {
            itemLines.add(entry.getValue() + " × " + entry.getKey().getName());
        }
        controller.placeOrder(itemLines);
        cart.clear();
        render();
    }

    private void change(MenuOption option, int delta) {
        final int quantity = cart.getOrDefault(option, 0) + delta;
        if (quantity <= 0) {
            cart.remove(option);
        }
        else {
            cart.put(option, quantity);
        }
        render();
    }

    private void render() {
        grid.removeAll();
        for (MenuOption option : options) {
            if (ALL.equals(category) || option.getCategory().equals(category)) {
                grid.add(new Cell(option, cart.getOrDefault(option, 0)));
            }
        }
        grid.revalidate();
        grid.repaint();

        lines.removeAll();
        long sum = 0;
        for (Map.Entry<MenuOption, Integer> entry : cart.entrySet()) {
            final long lineTotal = entry.getKey().getPriceCents() * entry.getValue();
            sum += lineTotal;
            if (lines.getComponentCount() > 0) {
                lines.add(Box.createVerticalStrut(14));
            }
            lines.add(new OrderLine(entry.getValue(), entry.getKey().getName(), null, money(lineTotal)));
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
        orderTitle.setText("Order #" + controller.getNextOrderNumber());
        total.setText(money(sum));
        placeOrder.setEnabled(!cart.isEmpty());
        cancel.setEnabled(!cart.isEmpty());
    }

    private Set<String> categories() {
        final Set<String> result = new LinkedHashSet<>();
        result.add(ALL);
        for (MenuOption option : options) {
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
            card = new MenuCard(option, quantity > 0);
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

    /** Card/Menu item in its Default, Sold out and In order states. */
    private static final class MenuCard extends JPanel {
        private static final int IMAGE_HEIGHT = 104;
        private final MenuOption option;
        private final boolean inOrder;

        MenuCard(MenuOption option, boolean inOrder) {
            this.option = option;
            this.inOrder = inOrder;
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
