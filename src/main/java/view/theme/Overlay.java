package view.theme;

import java.awt.AlphaComposite;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Point;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.event.ActionEvent;
import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;
import java.awt.event.KeyEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import javax.swing.AbstractAction;
import javax.swing.JComponent;
import javax.swing.JLayeredPane;
import javax.swing.JRootPane;
import javax.swing.KeyStroke;
import javax.swing.SwingUtilities;

/**
 * Dropdowns and modals drawn inside the window, on the root pane's layered pane.
 * A JPopupMenu or JDialog on macOS is a separate native window with its own square
 * border and padding, which breaks the rounded Figma cards. Clicking outside the
 * content or pressing Escape closes it.
 */
public final class Overlay {
    private static final String ESCAPE = "overlay.close";
    private static final Color SCRIM = new Color(0x1F, 0x1F, 0x21, 90);

    private final JLayeredPane layers;
    private final Backdrop backdrop;
    private final JRootPane root;
    private final ComponentAdapter resize = new ComponentAdapter() {
        @Override
        public void componentResized(ComponentEvent event) {
            backdrop.setBounds(0, 0, layers.getWidth(), layers.getHeight());
            backdrop.revalidate();
        }
    };

    private Overlay(JRootPane root, JComponent content, Component anchor, boolean modal) {
        this.root = root;
        this.layers = root.getLayeredPane();
        this.backdrop = new Backdrop(content, anchor, modal);
    }

    /** Shows the content under the anchor, lined up with its right edge. */
    public static Overlay dropdown(Component anchor, JComponent content) {
        return show(anchor, content, anchor, false);
    }

    /** Shows the content in the middle of the window, over a dimmed background. */
    public static Overlay modal(Component owner, JComponent content) {
        return show(owner, content, null, true);
    }

    private static Overlay show(Component owner, JComponent content, Component anchor, boolean modal) {
        final JRootPane root = SwingUtilities.getRootPane(owner);
        if (root == null) {
            throw new IllegalStateException("An overlay needs a component that is inside a window.");
        }
        final Overlay overlay = new Overlay(root, content, anchor, modal);
        overlay.open(modal ? JLayeredPane.MODAL_LAYER : JLayeredPane.POPUP_LAYER);
        return overlay;
    }

    private void open(Integer layer) {
        backdrop.setBounds(0, 0, layers.getWidth(), layers.getHeight());
        layers.add(backdrop, layer);
        layers.addComponentListener(resize);
        root.getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW).put(KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0),
                ESCAPE);
        root.getActionMap().put(ESCAPE, new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent event) {
                close();
            }
        });
        backdrop.revalidate();
        layers.repaint();
    }

    /** True until {@link #close} runs. */
    public boolean isOpen() {
        return backdrop.getParent() != null;
    }

    public void close() {
        if (!isOpen()) {
            return;
        }
        layers.remove(backdrop);
        layers.removeComponentListener(resize);
        root.getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW).remove(KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0));
        root.getActionMap().remove(ESCAPE);
        layers.repaint();
    }

    /** Covers the window, places the content, and closes on a click outside it. */
    private final class Backdrop extends JComponent {
        private final JComponent content;
        private final Component anchor;
        private final boolean modal;

        Backdrop(JComponent content, Component anchor, boolean modal) {
            this.content = content;
            this.anchor = anchor;
            this.modal = modal;
            setLayout(null);
            add(content);
            addMouseListener(new MouseAdapter() {
                @Override
                public void mousePressed(MouseEvent event) {
                    if (!content.getBounds().contains(event.getPoint())) {
                        close();
                    }
                }
            });
        }

        @Override
        public void doLayout() {
            final Dimension size = content.getPreferredSize();
            final int width = Math.min(size.width, Math.max(0, getWidth() - 32));
            final int height = Math.min(size.height, Math.max(0, getHeight() - 32));
            if (anchor == null) {
                content.setBounds((getWidth() - width) / 2, (getHeight() - height) / 2, width, height);
            }
            else {
                final Point corner = SwingUtilities.convertPoint(anchor, anchor.getWidth(), anchor.getHeight(), this);
                final int x = Math.max(8, Math.min(corner.x - width, getWidth() - width - 8));
                content.setBounds(x, corner.y + 6, width, height);
            }
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            final Graphics2D g = (Graphics2D) graphics.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            if (modal) {
                g.setColor(SCRIM);
                g.fillRect(0, 0, getWidth(), getHeight());
            }
            // A soft shadow under the card: a few widening, fading rounded rectangles.
            final Rectangle card = content.getBounds();
            for (int spread = 1; spread <= 8; spread++) {
                g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 0.035f));
                g.setColor(Color.BLACK);
                g.fillRoundRect(card.x - spread, card.y - spread + 4, card.width + spread * 2,
                        card.height + spread * 2, Theme.RADIUS_LG * 2 + spread, Theme.RADIUS_LG * 2 + spread);
            }
            g.dispose();
        }
    }
}
