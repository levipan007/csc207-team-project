package view.theme;

import java.awt.BorderLayout;
import java.awt.Color;
import javax.swing.BorderFactory;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;

/** Pieces every screen shares: the page title block, white cards and stat cards. */
public final class Page {
    private Page() {
    }

    /** The screen's title, with a quieter line under it (or none when the subtitle is null). */
    public static JComponent header(String title, JComponent subtitle) {
        final JLabel heading = new JLabel(title);
        heading.setFont(Theme.bold(22));
        heading.setForeground(Theme.TEXT_PRIMARY);
        final JPanel block = new JPanel(new BorderLayout(0, 4));
        block.setOpaque(false);
        block.add(heading, BorderLayout.NORTH);
        if (subtitle != null) {
            block.add(subtitle, BorderLayout.CENTER);
        }
        return block;
    }

    /** A secondary line of text, e.g. under a title. */
    public static JLabel subtitle(JLabel label) {
        label.setFont(Theme.regular(14));
        label.setForeground(Theme.TEXT_SECONDARY);
        return label;
    }

    /** A white rounded card with the standard padding. */
    public static RoundedPanel card(java.awt.LayoutManager layout) {
        final RoundedPanel card = new RoundedPanel(layout, Theme.BG_SURFACE, Theme.BORDER_DEFAULT, Theme.RADIUS_LG);
        card.setBorder(BorderFactory.createEmptyBorder(16, 16, 16, 16));
        return card;
    }

    /** A stat card: a small label over a big number. The value label keeps its name for tests. */
    public static JComponent stat(String title, JLabel value) {
        final RoundedPanel card = card(new BorderLayout(0, 6));
        card.setBorder(BorderFactory.createEmptyBorder(16, 20, 16, 20));
        final JLabel label = new JLabel(title);
        label.setFont(Theme.medium(13));
        label.setForeground(Theme.TEXT_SECONDARY);
        value.setFont(Theme.bold(28));
        value.setForeground(Theme.TEXT_PRIMARY);
        value.getAccessibleContext().setAccessibleName(title);
        card.add(label, BorderLayout.NORTH);
        card.add(value, BorderLayout.CENTER);
        return card;
    }

    /** Styles a status line: red for errors, grey otherwise. */
    public static void status(JComponent label, boolean error) {
        label.setFont(Theme.medium(14));
        label.setForeground(error ? Theme.TEXT_DANGER : Theme.TEXT_SECONDARY);
    }

    /** Green for good news, e.g. "Truck saved." */
    public static Color success() {
        return Theme.TEXT_SUCCESS;
    }
}
