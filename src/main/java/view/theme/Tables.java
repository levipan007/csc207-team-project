package view.theme;

import java.awt.Component;
import java.awt.Dimension;
import javax.swing.BorderFactory;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.SwingConstants;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.JTableHeader;
import javax.swing.table.TableCellRenderer;
import javax.swing.table.TableColumn;

/**
 * The Figma Table: roomy rows split by thin lines, a quiet header, and an accent
 * tint on the selected row. Call it after setting any column renderers, since it
 * wraps them to add the cell padding.
 */
public final class Tables {
    private static final int PADDING = 10;

    private Tables() {
    }

    /** Styles the table and its scroll pane in place. */
    public static void style(JTable table, JScrollPane pane) {
        table.setFont(Theme.regular(14));
        table.setForeground(Theme.TEXT_PRIMARY);
        table.setBackground(Theme.BG_SURFACE);
        table.setRowHeight(44);
        table.setShowVerticalLines(false);
        table.setShowHorizontalLines(true);
        table.setGridColor(Theme.BORDER_DEFAULT);
        table.setIntercellSpacing(new Dimension(0, 1));
        table.setSelectionBackground(Theme.BG_ACCENT_SUBTLE);
        table.setSelectionForeground(Theme.TEXT_PRIMARY);
        table.setFillsViewportHeight(true);
        for (int index = 0; index < table.getColumnModel().getColumnCount(); index++) {
            final TableColumn column = table.getColumnModel().getColumn(index);
            final TableCellRenderer base = column.getCellRenderer() != null ? column.getCellRenderer()
                    : table.getDefaultRenderer(table.getModel().getColumnClass(column.getModelIndex()));
            column.setCellRenderer(padded(base));
        }

        final JTableHeader header = table.getTableHeader();
        header.setReorderingAllowed(false);
        header.setBackground(Theme.BG_SURFACE);
        header.setPreferredSize(new Dimension(header.getPreferredSize().width, 40));
        header.setDefaultRenderer(new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable owner, Object value, boolean selected,
                                                           boolean focused, int row, int column) {
                super.getTableCellRendererComponent(owner, value, false, false, row, column);
                setFont(Theme.semibold(12));
                setForeground(Theme.TEXT_SECONDARY);
                setBackground(Theme.BG_SURFACE);
                setHorizontalAlignment(SwingConstants.LEFT);
                setBorder(BorderFactory.createCompoundBorder(
                        BorderFactory.createMatteBorder(0, 0, 1, 0, Theme.BORDER_DEFAULT),
                        BorderFactory.createEmptyBorder(0, PADDING, 0, PADDING)));
                return this;
            }
        });

        // Swing only attaches the header when the table first goes on screen; attach it now.
        pane.setColumnHeaderView(header);
        pane.setBorder(BorderFactory.createEmptyBorder());
        pane.setViewportBorder(null);
        pane.getViewport().setBackground(Theme.BG_SURFACE);
        pane.setBackground(Theme.BG_SURFACE);
        pane.getVerticalScrollBar().setUI(new ThinScrollBarUI());
        pane.getVerticalScrollBar().setOpaque(false);
    }

    /** Pads every cell and drops Swing's focus rectangle. */
    private static TableCellRenderer padded(TableCellRenderer base) {
        return (owner, value, selected, focused, row, column) -> {
            final Component cell = base.getTableCellRendererComponent(owner, value, selected, false, row, column);
            if (cell instanceof JComponent) {
                ((JComponent) cell).setBorder(BorderFactory.createEmptyBorder(0, PADDING, 0, PADDING));
            }
            if (cell instanceof JLabel) {
                cell.setFont(Theme.regular(14));
            }
            return cell;
        };
    }
}
