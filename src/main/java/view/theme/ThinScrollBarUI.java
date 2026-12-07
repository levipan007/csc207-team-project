package view.theme;

import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.plaf.basic.BasicScrollBarUI;

/** The 4px rounded scrollbar from the Figma order panel. */
public final class ThinScrollBarUI extends BasicScrollBarUI {
    private static final int WIDTH = 8;

    @Override
    public Dimension getPreferredSize(JComponent component) {
        return new Dimension(WIDTH, WIDTH);
    }

    @Override
    protected JButton createDecreaseButton(int orientation) {
        return zeroButton();
    }

    @Override
    protected JButton createIncreaseButton(int orientation) {
        return zeroButton();
    }

    @Override
    protected void paintTrack(Graphics g, JComponent component, Rectangle bounds) {
    }

    @Override
    protected void paintThumb(Graphics graphics, JComponent component, Rectangle bounds) {
        if (bounds.isEmpty()) {
            return;
        }
        final Graphics2D g = (Graphics2D) graphics.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setColor(isDragging ? Theme.TEXT_SECONDARY : Theme.BORDER_DEFAULT);
        g.fillRoundRect(bounds.x + WIDTH - 4, bounds.y, 4, bounds.height, 4, 4);
        g.dispose();
    }

    private static JButton zeroButton() {
        final JButton button = new JButton();
        button.setPreferredSize(new Dimension(0, 0));
        button.setMinimumSize(new Dimension(0, 0));
        button.setMaximumSize(new Dimension(0, 0));
        return button;
    }
}
