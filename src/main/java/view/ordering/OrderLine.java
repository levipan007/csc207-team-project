package view.ordering;

import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Dimension;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import javax.swing.BorderFactory;
import javax.swing.BoxLayout;
import javax.swing.JLabel;
import javax.swing.JPanel;
import view.theme.Theme;

/**
 * The Figma "Order line": an accent quantity, the item with an optional note
 * under it, and an optional price. Used by the order panel and the tickets.
 */
final class OrderLine extends JPanel {
    /** "2 × Burger (No onions)". A parenthesised number such as "Tacos (3)" stays part of the name. */
    private static final Pattern FORMAT = Pattern.compile(
            "^(\\d+)\\s*[×xX]\\s*(.+?)(?:\\s+\\(([^()]*\\p{L}[^()]*)\\))?$");

    OrderLine(int quantity, String item, String note, String price) {
        super(new BorderLayout(12, 0));
        setOpaque(false);
        setAlignmentX(Component.LEFT_ALIGNMENT);

        final JLabel qty = new JLabel(String.valueOf(quantity));
        qty.setFont(Theme.semibold(15));
        qty.setForeground(Theme.TEXT_ACCENT);
        qty.setVerticalAlignment(JLabel.TOP);
        qty.setPreferredSize(new Dimension(22, 20));
        add(qty, BorderLayout.WEST);

        final JPanel text = new JPanel();
        text.setOpaque(false);
        text.setLayout(new BoxLayout(text, BoxLayout.Y_AXIS));
        final JLabel name = new JLabel(item);
        name.setFont(Theme.semibold(15));
        name.setForeground(Theme.TEXT_PRIMARY);
        text.add(name);
        if (note != null && !note.isEmpty()) {
            final JLabel noteLabel = new JLabel(note);
            noteLabel.setFont(Theme.regular(13));
            noteLabel.setForeground(Theme.TEXT_SECONDARY);
            noteLabel.setBorder(BorderFactory.createEmptyBorder(2, 0, 0, 0));
            text.add(noteLabel);
        }
        add(text, BorderLayout.CENTER);

        if (price != null) {
            final JLabel priceLabel = new JLabel(price);
            priceLabel.setFont(Theme.medium(15));
            priceLabel.setForeground(Theme.TEXT_PRIMARY);
            priceLabel.setVerticalAlignment(JLabel.TOP);
            add(priceLabel, BorderLayout.EAST);
        }
    }

    /** Builds a line from a board item line such as "2 × Burger (No onions)". */
    static OrderLine fromItemLine(String line) {
        final Matcher matcher = FORMAT.matcher(line.trim());
        if (!matcher.matches()) {
            return new OrderLine(1, line, null, null);
        }
        return new OrderLine(Integer.parseInt(matcher.group(1)), matcher.group(2), matcher.group(3), null);
    }

    @Override
    public Dimension getMaximumSize() {
        return new Dimension(Integer.MAX_VALUE, getPreferredSize().height);
    }
}
