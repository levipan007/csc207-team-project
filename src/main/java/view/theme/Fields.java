package view.theme;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Component;
import java.awt.Container;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Insets;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.event.FocusAdapter;
import java.awt.event.FocusEvent;
import java.awt.event.MouseWheelListener;
import java.awt.geom.RoundRectangle2D;
import javax.swing.BorderFactory;
import javax.swing.DefaultListCellRenderer;
import javax.swing.Icon;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JPasswordField;
import javax.swing.JScrollBar;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.SwingUtilities;
import javax.swing.border.AbstractBorder;
import javax.swing.plaf.basic.BasicComboBoxUI;
import javax.swing.text.JTextComponent;

/**
 * The Figma Input: text fields and text areas with a rounded outline that turns
 * accent while typing, plus field labels and a checkbox. These style existing
 * Swing components, so each screen keeps its own fields and listeners.
 */
public final class Fields {
    private static final int RADIUS = 10;

    private Fields() {
    }

    /** Styles a text or password field in place and returns it. */
    public static <T extends JTextComponent> T style(T field) {
        field.setFont(Theme.regular(14));
        field.setForeground(Theme.TEXT_PRIMARY);
        field.setDisabledTextColor(Theme.TEXT_SECONDARY);
        field.setCaretColor(Theme.TEXT_PRIMARY);
        field.setSelectionColor(Theme.BG_ACCENT_SUBTLE);
        field.setSelectedTextColor(Theme.TEXT_PRIMARY);
        field.setBackground(Theme.BG_SURFACE);
        field.setOpaque(false);
        field.setBorder(new Outline(field, new Insets(9, 12, 9, 12)));
        if (field instanceof JPasswordField) {
            // The macOS look hides passwords with "●", which Host Grotesk doesn't have,
            // so it showed as missing-character boxes. "•" is in the font.
            ((JPasswordField) field).setEchoChar('\u2022');
        }
        repaintOnFocus(field, field);
        return field;
    }

    /** A text area in a rounded, borderless scroll pane of the given height. */
    public static JScrollPane area(JTextArea area, int height) {
        area.setFont(Theme.regular(14));
        area.setForeground(Theme.TEXT_PRIMARY);
        area.setCaretColor(Theme.TEXT_PRIMARY);
        area.setSelectionColor(Theme.BG_ACCENT_SUBTLE);
        area.setLineWrap(true);
        area.setWrapStyleWord(true);
        area.setOpaque(false);
        area.setBorder(BorderFactory.createEmptyBorder(8, 10, 8, 10));
        final JScrollPane pane = new JScrollPane(area, JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED,
                JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        pane.setOpaque(false);
        pane.getViewport().setOpaque(false);
        pane.setBorder(new Outline(area, new Insets(2, 2, 2, 2)));
        pane.getVerticalScrollBar().setUI(new ThinScrollBarUI());
        pane.getVerticalScrollBar().setOpaque(false);
        pane.setPreferredSize(new Dimension(200, height));
        repaintOnFocus(area, pane);
        passWheelToParent(pane);
        return pane;
    }

    /**
     * A scroll pane inside a scrolling form normally swallows the mouse wheel, so the
     * form stops scrolling while the pointer is over the box. This lets the box scroll
     * only when it has more text than fits, and hands the wheel to the form otherwise.
     */
    static void passWheelToParent(JScrollPane pane) {
        for (MouseWheelListener listener : pane.getMouseWheelListeners()) {
            pane.removeMouseWheelListener(listener);
        }
        pane.addMouseWheelListener(event -> {
            final JScrollBar bar = pane.getVerticalScrollBar();
            final boolean down = event.getPreciseWheelRotation() > 0;
            final boolean canScroll = bar.isVisible() && bar.getMaximum() > bar.getVisibleAmount()
                    && (down ? bar.getValue() + bar.getVisibleAmount() < bar.getMaximum() : bar.getValue() > 0);
            if (canScroll) {
                final int step = Math.max(1, bar.getUnitIncrement(down ? 1 : -1)) * event.getScrollAmount();
                bar.setValue(bar.getValue() + (int) Math.round(event.getPreciseWheelRotation() * step));
                return;
            }
            final Container outer = SwingUtilities.getAncestorOfClass(JScrollPane.class, pane.getParent());
            if (outer != null) {
                outer.dispatchEvent(SwingUtilities.convertMouseEvent(pane, event, outer));
            }
        });
    }

    /** A dropdown with the field outline, a chevron and padded options. */
    public static <T> JComboBox<T> combo(JComboBox<T> combo) {
        combo.setUI(new BasicComboBoxUI() {
            @Override
            protected JButton createArrowButton() {
                final JButton arrow = new JButton() {
                    @Override
                    protected void paintComponent(Graphics graphics) {
                        final Graphics2D g = (Graphics2D) graphics.create();
                        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                        g.setColor(Theme.TEXT_SECONDARY);
                        g.setStroke(new BasicStroke(1.6f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                        final int cx = getWidth() / 2 - 2;
                        final int cy = getHeight() / 2;
                        g.drawPolyline(new int[] {cx - 4, cx, cx + 4}, new int[] {cy - 2, cy + 2, cy - 2}, 3);
                        g.dispose();
                    }
                };
                arrow.setName("ComboBox.arrowButton");
                arrow.setContentAreaFilled(false);
                arrow.setBorderPainted(false);
                arrow.setFocusPainted(false);
                arrow.setOpaque(false);
                arrow.setPreferredSize(new Dimension(28, 28));
                return arrow;
            }

            @Override
            public void paintCurrentValueBackground(Graphics g, Rectangle bounds, boolean hasFocus) {
                // The combo's own background shows through; no highlight block.
            }

            @Override
            public void paintCurrentValue(Graphics g, Rectangle bounds, boolean hasFocus) {
                // When focused, the basic UI repaints the value in the list's selection
                // colour (white), so it vanished on our white field. The outline shows focus.
                super.paintCurrentValue(g, bounds, false);
            }
        });
        combo.setFont(Theme.medium(14));
        combo.setForeground(Theme.TEXT_PRIMARY);
        combo.setBackground(Theme.BG_SURFACE);
        combo.setOpaque(false);
        combo.setBorder(new Outline(combo, new Insets(6, 12, 6, 4)));
        combo.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        combo.setRenderer(new DefaultListCellRenderer() {
            @Override
            public Component getListCellRendererComponent(JList<?> list, Object value, int index, boolean selected,
                                                          boolean focused) {
                super.getListCellRendererComponent(list, value, index, selected, false);
                setFont(Theme.medium(14));
                setBorder(BorderFactory.createEmptyBorder(index < 0 ? 0 : 8, index < 0 ? 0 : 12,
                        index < 0 ? 0 : 8, 12));
                setBackground(selected && index >= 0 ? Theme.BG_ACCENT_SUBTLE : Theme.BG_SURFACE);
                setForeground(Theme.TEXT_PRIMARY);
                setOpaque(index >= 0);
                return this;
            }
        });
        repaintOnFocus(combo, combo);
        return combo;
    }

    /** The label above a field. */
    public static JLabel label(String text) {
        final JLabel label = new JLabel(text);
        label.setFont(Theme.semibold(13));
        label.setForeground(Theme.TEXT_PRIMARY);
        return label;
    }

    /** A checkbox with a rounded box that fills with the accent colour when ticked. */
    public static JCheckBox checkbox(JCheckBox box) {
        box.setFont(Theme.medium(14));
        box.setForeground(Theme.TEXT_PRIMARY);
        box.setOpaque(false);
        box.setFocusPainted(false);
        box.setIconTextGap(8);
        box.setIcon(new CheckIcon(false));
        box.setSelectedIcon(new CheckIcon(true));
        box.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        return box;
    }

    private static void repaintOnFocus(Component focusable, JComponent outlined) {
        focusable.addFocusListener(new FocusAdapter() {
            @Override
            public void focusGained(FocusEvent event) {
                outlined.repaint();
            }

            @Override
            public void focusLost(FocusEvent event) {
                outlined.repaint();
            }
        });
    }

    /** Fills the field white and outlines it: accent while focused, grey otherwise. */
    private static final class Outline extends AbstractBorder {
        private final Component focusable;
        private final Insets insets;

        Outline(Component focusable, Insets insets) {
            this.focusable = focusable;
            this.insets = insets;
        }

        @Override
        public void paintBorder(Component c, Graphics graphics, int x, int y, int width, int height) {
            final Graphics2D g = (Graphics2D) graphics.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            final boolean focused = focusable.hasFocus();
            final float stroke = focused ? 1.5f : 1f;
            final RoundRectangle2D shape = new RoundRectangle2D.Float(x + stroke / 2, y + stroke / 2,
                    width - stroke, height - stroke, RADIUS * 2, RADIUS * 2);
            g.setColor(focused ? Theme.BORDER_ACCENT : Theme.BORDER_DEFAULT);
            g.setStroke(new BasicStroke(stroke));
            g.draw(shape);
            g.dispose();
        }

        @Override
        public Insets getBorderInsets(Component c) {
            return new Insets(insets.top, insets.left, insets.bottom, insets.right);
        }

        @Override
        public Insets getBorderInsets(Component c, Insets target) {
            target.set(insets.top, insets.left, insets.bottom, insets.right);
            return target;
        }
    }

    /** The checkbox's box: an outlined rounded square, or an accent one with a tick. */
    private static final class CheckIcon implements Icon {
        private static final int SIZE = 18;
        private final boolean ticked;

        CheckIcon(boolean ticked) {
            this.ticked = ticked;
        }

        @Override
        public void paintIcon(Component c, Graphics graphics, int x, int y) {
            final Graphics2D g = (Graphics2D) graphics.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            final RoundRectangle2D shape = new RoundRectangle2D.Float(x + 0.5f, y + 0.5f, SIZE - 1, SIZE - 1, 9, 9);
            if (ticked) {
                g.setColor(Theme.BG_ACCENT);
                g.fill(shape);
                g.setColor(Color.WHITE);
                g.setStroke(new BasicStroke(2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                g.drawPolyline(new int[] {x + 5, x + 8, x + 13}, new int[] {y + 9, y + 12, y + 6}, 3);
            }
            else {
                g.setColor(Theme.BG_SURFACE);
                g.fill(shape);
                g.setColor(Theme.BORDER_DEFAULT);
                g.setStroke(new BasicStroke(1.2f));
                g.draw(shape);
            }
            g.dispose();
        }

        @Override
        public int getIconWidth() {
            return SIZE;
        }

        @Override
        public int getIconHeight() {
            return SIZE;
        }
    }
}
