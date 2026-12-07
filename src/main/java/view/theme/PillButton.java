package view.theme;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.RoundRectangle2D;
import javax.swing.JButton;

/** The Figma Button component: a fully rounded, flat button in one of four styles. */
public final class PillButton extends JButton {
    /** Button/Primary, Button/Secondary, Button/Accent and Button/Danger. */
    public enum Style { PRIMARY, SECONDARY, ACCENT, DANGER }

    private final Style style;
    private final int height;

    public PillButton(String text, Style style) {
        this(text, style, 39);
    }

    public PillButton(String text, Style style, int height) {
        super(text);
        this.style = style;
        this.height = height;
        setFont(Theme.semibold(14));
        setContentAreaFilled(false);
        setBorderPainted(false);
        setFocusPainted(false);
        setOpaque(false);
        setRolloverEnabled(true);
        setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
    }

    @Override
    public Dimension getPreferredSize() {
        final FontMetrics metrics = getFontMetrics(getFont());
        return new Dimension(metrics.stringWidth(getText()) + 32, height);
    }

    @Override
    public Dimension getMinimumSize() {
        return new Dimension(super.getMinimumSize().width, height);
    }

    @Override
    protected void paintComponent(Graphics graphics) {
        final Graphics2D g = (Graphics2D) graphics.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        final int w = getWidth();
        final int h = getHeight();
        final RoundRectangle2D shape = new RoundRectangle2D.Float(0.5f, 0.5f, w - 1f, h - 1f, h, h);
        Color fill = fill();
        if (getModel().isPressed()) {
            fill = fill.darker();
        }
        else if (getModel().isRollover()) {
            fill = blend(fill, style == Style.SECONDARY ? Theme.BG_SUBTLE : Color.BLACK, 0.08f);
        }
        g.setColor(fill);
        g.fill(shape);
        if (style == Style.SECONDARY) {
            g.setColor(Theme.BORDER_DEFAULT);
            g.setStroke(new BasicStroke(1f));
            g.draw(shape);
        }
        g.setFont(getFont());
        g.setColor(isEnabled() ? textColor() : Theme.TEXT_DISABLED);
        final FontMetrics metrics = g.getFontMetrics();
        final int x = (w - metrics.stringWidth(getText())) / 2;
        final int y = (h - metrics.getHeight()) / 2 + metrics.getAscent();
        g.drawString(getText(), x, y);
        g.dispose();
    }

    private Color fill() {
        if (!isEnabled()) {
            return Theme.BG_SUBTLE;
        }
        switch (style) {
            case PRIMARY:
                return Theme.BG_INVERSE;
            case ACCENT:
                return Theme.BG_ACCENT;
            case DANGER:
                return Theme.BG_DANGER_SUBTLE;
            default:
                return Theme.BG_SURFACE;
        }
    }

    private Color textColor() {
        switch (style) {
            case PRIMARY:
            case ACCENT:
                return Theme.TEXT_ON_FILL;
            case DANGER:
                return Theme.TEXT_DANGER;
            default:
                return Theme.TEXT_PRIMARY;
        }
    }

    private static Color blend(Color base, Color over, float amount) {
        return new Color(
                Math.round(base.getRed() * (1 - amount) + over.getRed() * amount),
                Math.round(base.getGreen() * (1 - amount) + over.getGreen() * amount),
                Math.round(base.getBlue() * (1 - amount) + over.getBlue() * amount));
    }
}
