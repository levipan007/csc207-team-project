package view.analysis.weekly_earnings;

import interface_adapter.analysis.weekly_earnings.WeeklyEarningsController;
import interface_adapter.analysis.weekly_earnings.WeeklyEarningsRow;
import interface_adapter.analysis.weekly_earnings.WeeklyEarningsState;
import interface_adapter.analysis.weekly_earnings.WeeklyEarningsViewModel;
import interface_adapter.analysis.weekly_earnings.WeeklyEarningsViewModelListener;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.GridLayout;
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
import view.theme.Fields;
import view.theme.Page;
import view.theme.Tables;
import view.theme.Theme;

/**
 * The "Weekly earnings" screen. Sends the chosen week to {@link WeeklyEarningsController}
 * and redraws whenever {@link WeeklyEarningsViewModel} changes. No calculations happen here.
 */
public final class WeeklyEarningsView extends JPanel implements WeeklyEarningsViewModelListener {
    /** Labels shown in the week picker. The selected index is how many weeks ago the week is. */
    private static final String[] WEEK_LABELS = {"This week", "Last week", "2 weeks ago", "3 weeks ago"};

    private final WeeklyEarningsViewModel viewModel;
    private final WeeklyEarningsController controller;
    private final JComboBox<String> week = new JComboBox<>(WEEK_LABELS);
    private final JLabel weekLabel = new JLabel(" ");
    private final JLabel total = new JLabel("—");
    private final JLabel change = new JLabel("—");
    private final JLabel message = new JLabel(" ");
    private final DayTableModel tableModel = new DayTableModel();

    public WeeklyEarningsView(WeeklyEarningsViewModel viewModel, WeeklyEarningsController controller) {
        super(new BorderLayout(0, 14));
        this.viewModel = Objects.requireNonNull(viewModel);
        this.controller = Objects.requireNonNull(controller);
        setBorder(BorderFactory.createEmptyBorder(16, 24, 16, 24));
        setBackground(Theme.BG_CANVAS);

        final JPanel top = new JPanel(new BorderLayout(0, 16));
        top.setOpaque(false);
        weekLabel.setName("weekly.weekLabel");
        top.add(Page.header("Weekly earnings", Page.subtitle(weekLabel)), BorderLayout.NORTH);
        top.add(buildFilters(), BorderLayout.CENTER);
        add(top, BorderLayout.NORTH);

        final JTable table = new JTable(tableModel);
        table.setName("weekly.table");
        table.getAccessibleContext().setAccessibleName("Revenue for each day of the week");
        final JScrollPane scroll = new JScrollPane(table);
        Tables.style(table, scroll);
        final JPanel card = Page.card(new BorderLayout());
        card.add(scroll, BorderLayout.CENTER);
        add(card, BorderLayout.CENTER);

        add(buildSummary(), BorderLayout.SOUTH);

        viewModel.addListener(this);
        render();
    }

    /** Asks the controller for the report of the selected week. */
    public void refresh() {
        controller.execute(week.getSelectedIndex());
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
        week.setName("weekly.week");
        // Reload as soon as the user picks a different week.
        week.addActionListener(event -> refresh());
        Fields.combo(week);
        filters.add(Fields.label("Week"));
        filters.add(week);
        return filters;
    }

    private JPanel buildSummary() {
        total.setName("weekly.total");
        change.setName("weekly.change");
        message.setName("weekly.message");
        final JPanel stats = new JPanel(new GridLayout(1, 2, 16, 0));
        stats.setOpaque(false);
        stats.add(Page.stat("Week total", total));
        stats.add(Page.stat("Change from the week before", change));
        final JPanel summary = new JPanel(new BorderLayout(0, 10));
        summary.setOpaque(false);
        summary.add(stats, BorderLayout.CENTER);
        summary.add(message, BorderLayout.SOUTH);
        return summary;
    }

    /** Redraws everything from the view model's current state. */
    private void render() {
        final WeeklyEarningsState state = viewModel.getState();
        weekLabel.setText(state.getWeekLabel().isEmpty() ? " " : state.getWeekLabel());
        tableModel.setRows(state.getRows());
        total.setText(state.getTotal().isEmpty() ? "—" : state.getTotal());
        change.setText(state.getChange().isEmpty() ? "—" : state.getChange());
        message.setText(state.getMessage().isEmpty() ? " " : state.getMessage());
        Page.status(message, state.isError());
    }

    /** Shows the seven day rows from the view model. */
    private static final class DayTableModel extends AbstractTableModel {
        private static final String[] COLUMNS = {"Day", "Revenue"};
        private List<WeeklyEarningsRow> rows = new ArrayList<>();

        void setRows(List<WeeklyEarningsRow> newRows) {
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
            final WeeklyEarningsRow row = rows.get(rowIndex);
            if (columnIndex == 0) {
                return row.getDay();
            }
            return row.getRevenue();
        }
    }
}
