package view.analysis.weekly_earnings;

import interface_adapter.analysis.weekly_earnings.WeeklyEarningsController;
import interface_adapter.analysis.weekly_earnings.WeeklyEarningsRow;
import interface_adapter.analysis.weekly_earnings.WeeklyEarningsState;
import interface_adapter.analysis.weekly_earnings.WeeklyEarningsViewModel;
import interface_adapter.analysis.weekly_earnings.WeeklyEarningsViewModelListener;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.FlowLayout;
import java.awt.Font;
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
        setBorder(BorderFactory.createEmptyBorder(22, 24, 20, 24));

        final JLabel title = new JLabel("Weekly earnings");
        title.setFont(title.getFont().deriveFont(Font.BOLD, 25f));
        final JPanel top = new JPanel(new BorderLayout(0, 12));
        top.setOpaque(false);
        top.add(title, BorderLayout.NORTH);
        top.add(buildFilters(), BorderLayout.CENTER);
        weekLabel.setName("weekly.weekLabel");
        top.add(weekLabel, BorderLayout.SOUTH);
        add(top, BorderLayout.NORTH);

        final JTable table = new JTable(tableModel);
        table.setName("weekly.table");
        table.getAccessibleContext().setAccessibleName("Revenue for each day of the week");
        table.setRowHeight(30);
        table.setFillsViewportHeight(true);
        table.getTableHeader().setReorderingAllowed(false);
        add(new JScrollPane(table), BorderLayout.CENTER);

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
        filters.add(new JLabel("Week"));
        filters.add(week);
        return filters;
    }

    private JPanel buildSummary() {
        final JPanel summary = new JPanel(new GridLayout(3, 2, 12, 6));
        summary.setOpaque(false);
        total.setName("weekly.total");
        change.setName("weekly.change");
        message.setName("weekly.message");
        total.setFont(total.getFont().deriveFont(Font.BOLD, 16f));
        summary.add(new JLabel("Week total"));
        summary.add(total);
        summary.add(new JLabel("Change from the week before"));
        summary.add(change);
        summary.add(message);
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
        message.setForeground(state.isError() ? new Color(176, 0, 32) : new Color(76, 91, 103));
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
