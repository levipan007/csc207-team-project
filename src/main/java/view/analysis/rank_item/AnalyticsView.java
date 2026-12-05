package view.analysis.rank_item;

import interface_adapter.analysis.rank_item.RankItemController;
import interface_adapter.analysis.rank_item.RankItemRow;
import interface_adapter.analysis.rank_item.RankItemState;
import interface_adapter.analysis.rank_item.RankItemViewModel;
import interface_adapter.analysis.rank_item.RankItemViewModelListener;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.FlowLayout;
import java.awt.Font;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import javax.swing.BorderFactory;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.SwingUtilities;
import javax.swing.table.AbstractTableModel;

/**
 * The "Analysis" tab. Sends ranking requests to {@link RankItemController} and
 * redraws whenever {@link RankItemViewModel} changes. No calculations happen here.
 */
public final class AnalyticsView extends JPanel implements RankItemViewModelListener {
    /** Labels shown in the period picker, paired with the ISO-8601 periods the interactor parses. */
    private static final String[] PERIOD_LABELS = {"Last day", "Last 7 days", "Last 30 days", "Last year"};
    private static final String[] PERIOD_CODES = {"P1D", "P7D", "P30D", "P1Y"};
    /** Labels shown in the sort picker, paired with the keys the controller turns into a SortRanking. */
    private static final String[] SORT_LABELS = {"Units sold", "Revenue", "Least sold", "Trending"};
    private static final String[] SORT_CODES = {"units", "revenue", "least", "trending"};

    private final RankItemViewModel viewModel;
    private final RankItemController controller;
    private final JComboBox<String> period = new JComboBox<>(PERIOD_LABELS);
    private final JComboBox<String> sort = new JComboBox<>(SORT_LABELS);
    private final JLabel message = new JLabel(" ");
    private final RankTableModel tableModel = new RankTableModel();

    public AnalyticsView(RankItemViewModel viewModel, RankItemController controller) {
        super(new BorderLayout(0, 14));
        this.viewModel = Objects.requireNonNull(viewModel);
        this.controller = Objects.requireNonNull(controller);
        setBorder(BorderFactory.createEmptyBorder(22, 24, 20, 24));

        final JLabel title = new JLabel("Item ranking");
        title.setFont(title.getFont().deriveFont(Font.BOLD, 25f));
        final JPanel top = new JPanel(new BorderLayout(0, 12));
        top.setOpaque(false);
        top.add(title, BorderLayout.NORTH);
        top.add(buildFilters(), BorderLayout.CENTER);
        add(top, BorderLayout.NORTH);

        final JTable table = new JTable(tableModel);
        table.setName("analysis.table");
        table.getAccessibleContext().setAccessibleName("Menu items ranked by sales");
        table.setRowHeight(30);
        table.setFillsViewportHeight(true);
        table.getTableHeader().setReorderingAllowed(false);
        add(new JScrollPane(table), BorderLayout.CENTER);

        message.setName("analysis.message");
        add(message, BorderLayout.SOUTH);

        viewModel.addListener(this);
        render();
    }

    /** Asks the controller for a ranking over the selected period, sorted the selected way. */
    public void refresh() {
        final String periodCode = PERIOD_CODES[period.getSelectedIndex()];
        final String sortCode = SORT_CODES[sort.getSelectedIndex()];
        controller.execute(periodCode, sortCode);
    }

    @Override
    public void stateChanged() {
        if (SwingUtilities.isEventDispatchThread()) {
            render();
        }
        else {
            SwingUtilities.invokeLater(this::render);
        }
    }

    private JPanel buildFilters() {
        final JPanel filters = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        filters.setOpaque(false);
        period.setName("analysis.period");
        sort.setName("analysis.sort");
        // Re-rank as soon as the user picks a different period or sort.
        period.addActionListener(event -> refresh());
        sort.addActionListener(event -> refresh());
        filters.add(new JLabel("Period"));
        filters.add(period);
        filters.add(new JLabel("Sort by"));
        filters.add(sort);
        return filters;
    }

    /** Redraws everything from the view model's current state. */
    private void render() {
        final RankItemState state = viewModel.getState();
        tableModel.setRows(state.getRows());
        message.setText(state.getMessage().isEmpty() ? " " : state.getMessage());
        message.setForeground(state.isError() ? new Color(176, 0, 32) : new Color(76, 91, 103));
    }

    /** Shows the ranked rows from the view model. */
    private static final class RankTableModel extends AbstractTableModel {
        private static final String[] COLUMNS = {"Rank", "Item", "Units sold", "Revenue"};
        private List<RankItemRow> rows = new ArrayList<>();

        void setRows(List<RankItemRow> newRows) {
            rows = new ArrayList<>(newRows);
            fireTableDataChanged();
        }

        @Override
        public int getRowCount() { return rows.size(); }

        @Override
        public int getColumnCount() { return COLUMNS.length; }

        @Override
        public String getColumnName(int column) { return COLUMNS[column]; }

        @Override
        public Object getValueAt(int rowIndex, int columnIndex) {
            final RankItemRow row = rows.get(rowIndex);
            switch (columnIndex) {
                case 0: return row.getRank();
                case 1: return row.getItemName();
                case 2: return row.getUnitsSold();
                default: return row.getRevenue();
            }
        }
    }
}
