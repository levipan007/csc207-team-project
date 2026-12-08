package view.analysis.rank_item;

import interface_adapter.analysis.rank_item.RankItemController;
import interface_adapter.analysis.rank_item.RankItemRow;
import interface_adapter.analysis.rank_item.RankItemState;
import interface_adapter.analysis.rank_item.RankItemViewModel;
import interface_adapter.analysis.rank_item.RankItemViewModelListener;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.SwingUtilities;
import javax.swing.table.AbstractTableModel;
import view.theme.Fields;
import view.theme.Page;
import view.theme.Tables;
import view.theme.Theme;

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
        setBorder(BorderFactory.createEmptyBorder(16, 24, 16, 24));
        setBackground(Theme.BG_CANVAS);

        final JPanel top = new JPanel(new BorderLayout(0, 16));
        top.setOpaque(false);
        top.add(Page.header("Item ranking", Page.subtitle(new JLabel("Your best and worst sellers over a period."))),
                BorderLayout.NORTH);
        top.add(buildFilters(), BorderLayout.CENTER);
        add(top, BorderLayout.NORTH);

        final JTable table = new JTable(tableModel);
        table.setName("analysis.table");
        table.getAccessibleContext().setAccessibleName("Menu items ranked by sales");
        final JScrollPane scroll = new JScrollPane(table);
        Tables.style(table, scroll);
        final JPanel card = Page.card(new BorderLayout());
        card.add(scroll, BorderLayout.CENTER);
        add(card, BorderLayout.CENTER);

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
        Fields.combo(period);
        Fields.combo(sort);
        filters.add(Fields.label("Period"));
        filters.add(period);
        filters.add(Box.createHorizontalStrut(12));
        filters.add(Fields.label("Sort by"));
        filters.add(sort);
        return filters;
    }

    /** Redraws everything from the view model's current state. */
    private void render() {
        final RankItemState state = viewModel.getState();
        tableModel.setRows(state.getRows());
        message.setText(state.getMessage().isEmpty() ? " " : state.getMessage());
        Page.status(message, state.isError());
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
