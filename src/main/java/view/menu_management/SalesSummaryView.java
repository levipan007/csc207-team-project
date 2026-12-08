package view.menu_management;

import interface_adapter.menu_management.menu.MoneyFormatter;
import interface_adapter.menu_management.sales_summary.SalesSummaryState;
import interface_adapter.menu_management.sales_summary.SalesSummaryViewModel;
import interface_adapter.menu_management.sales_summary.SalesSummaryViewModelListener;
import interface_adapter.menu_management.view_sales_summary.ViewSalesSummaryController;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import javax.swing.table.AbstractTableModel;
import use_case.menu_management.view_sales_summary.TopItemData;
import use_case.menu_management.view_sales_summary.ViewSalesSummaryOutputData;
import view.theme.Fields;
import view.theme.Page;
import view.theme.PillButton;
import view.theme.Tables;
import view.theme.Theme;

/** Date-range sales report screen. All calculations stay in the use-case layer. */
public final class SalesSummaryView extends JPanel implements SalesSummaryViewModelListener {
    private final SalesSummaryViewModel viewModel;
    private final ViewSalesSummaryController controller;
    private final JTextField from = new JTextField(11);
    private final JTextField to = new JTextField(11);
    private final JLabel revenue = new JLabel("—");
    private final JLabel orders = new JLabel("—");
    private final JLabel items = new JLabel("—");
    private final JTextArea message = new JTextArea(2, 30);
    private final SalesTableModel tableModel = new SalesTableModel();

    public SalesSummaryView(SalesSummaryViewModel viewModel, ViewSalesSummaryController controller) {
        super(new BorderLayout(14, 18));
        this.viewModel = viewModel;
        this.controller = controller;
        setBorder(BorderFactory.createEmptyBorder(24, 24, 16, 24));
        setBackground(Theme.BG_CANVAS);
        JPanel top = new JPanel(new BorderLayout(0, 18));
        top.setOpaque(false);
        top.add(Page.header("Sales summary",
                Page.subtitle(new JLabel("Completed sales · Canadian dollars · Toronto dates"))), BorderLayout.NORTH);
        top.add(buildFilters(), BorderLayout.CENTER);
        JPanel metrics = new JPanel(new GridLayout(1, 3, 16, 0));
        metrics.setOpaque(false);
        revenue.setName("sales.revenue");
        orders.setName("sales.orders");
        items.setName("sales.items");
        metrics.add(Page.stat("Sales revenue", revenue));
        metrics.add(Page.stat("Completed orders", orders));
        metrics.add(Page.stat("Items sold", items));
        top.add(metrics, BorderLayout.SOUTH);
        add(top, BorderLayout.NORTH);
        JPanel centre = Page.card(new BorderLayout(0, 10));
        JLabel tableTitle = new JLabel("Items sold in this period");
        tableTitle.setFont(Theme.semibold(16));
        tableTitle.setForeground(Theme.TEXT_PRIMARY);
        tableTitle.setBorder(BorderFactory.createEmptyBorder(4, 4, 0, 0));
        centre.add(tableTitle, BorderLayout.NORTH);
        JTable table = new JTable(tableModel);
        table.setName("sales.table");
        table.getAccessibleContext().setAccessibleName("Sales by menu item");
        table.setRowHeight(34);
        table.setFillsViewportHeight(true);
        table.setShowVerticalLines(false);
        table.getTableHeader().setReorderingAllowed(false);
        JScrollPane salesTable = new JScrollPane(table);
        salesTable.setColumnHeaderView(table.getTableHeader());
        Tables.style(table, salesTable);
        centre.add(salesTable, BorderLayout.CENTER);
        add(centre, BorderLayout.CENTER);
        message.setName("sales.message");
        message.setEditable(false);
        message.setLineWrap(true);
        message.setWrapStyleWord(true);
        message.setPreferredSize(new Dimension(0, 44));
        message.setOpaque(false);
        message.setFont(Theme.medium(14));
        message.setBorder(BorderFactory.createEmptyBorder(12, 0, 0, 0));
        message.getAccessibleContext().setAccessibleName("Sales report status");
        add(message, BorderLayout.SOUTH);
        viewModel.addListener(this);
        setCurrentMonth();
        render();
    }

    public void loadCurrentMonth() {
        setCurrentMonth();
        refresh();
    }

    public void refresh() { controller.execute(from.getText(), to.getText()); }

    private void setCurrentMonth() {
        LocalDate today = LocalDate.now(ZoneId.of("America/Toronto"));
        from.setText(today.withDayOfMonth(1).toString());
        to.setText(today.toString());
    }

    private JPanel buildFilters() {
        JPanel filters = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        filters.setOpaque(false);
        from.setName("sales.from");
        to.setName("sales.to");
        from.setToolTipText("YYYY-MM-DD, inclusive");
        to.setToolTipText("YYYY-MM-DD, inclusive");
        Fields.style(from);
        Fields.style(to);
        JLabel startLabel = Fields.label("From");
        startLabel.setLabelFor(from);
        JLabel endLabel = Fields.label("To");
        endLabel.setLabelFor(to);
        JButton load = new PillButton("Show summary", PillButton.Style.PRIMARY);
        load.setName("sales.refresh");
        load.addActionListener(event -> refresh());
        JButton month = new PillButton("This month", PillButton.Style.SECONDARY);
        month.setName("sales.currentMonth");
        month.addActionListener(event -> loadCurrentMonth());
        from.addActionListener(event -> refresh());
        to.addActionListener(event -> refresh());
        filters.add(startLabel);
        filters.add(from);
        filters.add(endLabel);
        filters.add(to);
        filters.add(load);
        filters.add(month);
        return filters;
    }

    @Override
    public void stateChanged() {
        if (SwingUtilities.isEventDispatchThread()) {
            render();
        } else {
            SwingUtilities.invokeLater(this::render);
        }
    }

    private void render() {
        SalesSummaryState state = viewModel.getState();
        ViewSalesSummaryOutputData report = state.getReport();
        revenue.setText(report == null ? "—" : MoneyFormatter.format(report.getTotalRevenueCents()));
        orders.setText(report == null ? "—" : Integer.toString(report.getOrderCount()));
        items.setText(report == null ? "—" : Long.toString(report.getItemCount()));
        tableModel.setItems(report == null ? java.util.Collections.emptyList() : report.getTopItems());
        message.setText(state.getMessage());
        message.setForeground(state.isError() ? Theme.TEXT_DANGER : Theme.TEXT_SECONDARY);
    }

    private static final class SalesTableModel extends AbstractTableModel {
        private final String[] columns = {"Item", "Quantity sold", "Revenue"};
        private List<TopItemData> rows = new ArrayList<>();
        void setItems(List<TopItemData> value) {
            rows = new ArrayList<>(value);
            fireTableDataChanged();
        }
        @Override
        public int getRowCount() { return rows.size(); }
        @Override
        public int getColumnCount() { return columns.length; }
        @Override
        public String getColumnName(int column) { return columns[column]; }
        @Override
        public Object getValueAt(int row, int column) {
            TopItemData item = rows.get(row);
            switch (column) {
                case 0: return item.getName();
                case 1: return item.getQuantity();
                default: return MoneyFormatter.format(item.getRevenueCents());
            }
        }
    }
}
