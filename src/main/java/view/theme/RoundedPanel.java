package view.theme;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.LayoutManager;
import java.awt.RenderingHints;
import java.awt.geom.RoundRectangle2D;
import javax.swing.JPanel;

/** A panel with a rounded fill and an optional border drawn inside its bounds. */
public class RoundedPanel extends JPanel {
    private Color fill;
    private Color stroke;
    private float strokeWidth = 1f;
    private int radius;
    private float alpha = 1f;

    public RoundedPanel(LayoutManager layout, Color fill, Color stroke, int radius) {
        super(layout);
        this.fill = fill;
        this.stroke = stroke;
        this.radius = radius;
        setOpaque(false);
    }

    public void setFill(Color value) {
        fill = value;
        repaint();
    }

    public void setStroke(Color value, float width) {
        stroke = value;
        strokeWidth = width;
        repaint();
    }

    public void setRadius(int value) {
        radius = value;
        repaint();
    }

    /** Fades the panel and everything in it, e.g. for sold-out cards. */
    public void setAlpha(float value) {
        alpha = value;
        repaint();
    }

    @Override
    public void paint(Graphics graphics) {
        if (alpha >= 1f) {
            super.paint(graphics);
            return;
        }
        final Graphics2D g = (Graphics2D) graphics.create();
        g.setComposite(java.awt.AlphaComposite.getInstance(java.awt.AlphaComposite.SRC_OVER, alpha));
        super.paint(g);
        g.dispose();
    }

    @Override
    protected void paintComponent(Graphics graphics) {
        final Graphics2D g = (Graphics2D) graphics.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        final float arc = Math.min(radius * 2f, Math.min(getWidth(), getHeight()));
        if (fill != null) {
            g.setColor(fill);
            g.fill(new RoundRectangle2D.Float(0, 0, getWidth(), getHeight(), arc, arc));
        }
        g.dispose();
        super.paintComponent(graphics);
    }

    @Override
    protected void paintChildren(Graphics graphics) {
        super.paintChildren(graphics);
        if (stroke == null) {
            return;
        }
        final Graphics2D g = (Graphics2D) graphics.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setColor(stroke);
        g.setStroke(new BasicStroke(strokeWidth));
        final float inset = strokeWidth / 2f;
        final float arc = Math.min(radius * 2f, Math.min(getWidth(), getHeight())) - strokeWidth;
        g.draw(new RoundRectangle2D.Float(inset, inset, getWidth() - strokeWidth, getHeight() - strokeWidth,
                arc, arc));
        g.dispose();
    }
}
