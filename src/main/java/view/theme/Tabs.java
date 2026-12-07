package view.theme;

import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.Graphics;
import java.awt.Insets;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.ButtonGroup;
import javax.swing.JPanel;
import javax.swing.JTabbedPane;
import javax.swing.plaf.basic.BasicTabbedPaneUI;

/** Tab strips drawn in the design system instead of by the platform. */
public final class Tabs {
    private Tabs() {
    }

    /**
     * Hides the tabbed pane's own strip but keeps it switching screens, so any
     * listeners on it still work. Something else (the app bar, chips) picks the tab.
     */
    public static void hideStrip(JTabbedPane tabs) {
        tabs.setUI(new BasicTabbedPaneUI() {
            @Override
            protected int calculateTabAreaHeight(int placement, int runCount, int maxTabHeight) {
                return 0;
            }

            @Override
            protected Insets getContentBorderInsets(int placement) {
                return new Insets(0, 0, 0, 0);
            }

            @Override
            protected void paintContentBorder(Graphics g, int placement, int selectedIndex) {
            }

            @Override
            protected void paintTabArea(Graphics g, int placement, int selectedIndex) {
            }
        });
        tabs.setBorder(BorderFactory.createEmptyBorder());
        tabs.setOpaque(true);
        tabs.setBackground(Theme.BG_CANVAS);
    }

    /** The tabs as a row of chips above their screens, e.g. "Rank items" and "Weekly earnings". */
    public static JPanel chips(JTabbedPane tabs) {
        hideStrip(tabs);
        final JPanel row = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        row.setOpaque(false);
        row.setBorder(BorderFactory.createEmptyBorder(20, 24, 0, 24));
        final ButtonGroup group = new ButtonGroup();
        final Chip[] chips = new Chip[tabs.getTabCount()];
        for (int index = 0; index < tabs.getTabCount(); index++) {
            final int tab = index;
            chips[index] = new Chip(tabs.getTitleAt(index));
            chips[index].setName("tabs." + tabs.getTitleAt(index));
            chips[index].setSelected(index == tabs.getSelectedIndex());
            chips[index].addActionListener(event -> tabs.setSelectedIndex(tab));
            group.add(chips[index]);
            if (index > 0) {
                row.add(Box.createHorizontalStrut(8));
            }
            row.add(chips[index]);
        }
        tabs.addChangeListener(event -> {
            final int selected = tabs.getSelectedIndex();
            if (selected >= 0 && selected < chips.length) {
                chips[selected].setSelected(true);
            }
        });
        final JPanel panel = new JPanel(new BorderLayout());
        panel.setBackground(Theme.BG_CANVAS);
        panel.add(row, BorderLayout.NORTH);
        panel.add(tabs, BorderLayout.CENTER);
        return panel;
    }
}
