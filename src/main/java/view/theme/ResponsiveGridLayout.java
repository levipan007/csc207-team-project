package view.theme;

import java.awt.Component;
import java.awt.Container;
import java.awt.Dimension;
import java.awt.Insets;
import java.awt.LayoutManager;

/**
 * Lays children out in equal-width columns that fill the container's width.
 * It uses as many columns as fit at {@code minCellWidth}, so a narrow window
 * gets fewer, still reasonably wide, cards. Rows take their tallest child's height.
 */
public final class ResponsiveGridLayout implements LayoutManager {
    private final int minCellWidth;
    private final int hgap;
    private final int vgap;

    public ResponsiveGridLayout(int minCellWidth, int hgap, int vgap) {
        this.minCellWidth = minCellWidth;
        this.hgap = hgap;
        this.vgap = vgap;
    }

    public int columnsFor(int width) {
        return Math.max(1, (width + hgap) / (minCellWidth + hgap));
    }

    @Override
    public void addLayoutComponent(String name, Component component) {
    }

    @Override
    public void removeLayoutComponent(Component component) {
    }

    @Override
    public Dimension preferredLayoutSize(Container parent) {
        final Insets insets = parent.getInsets();
        final int width = parent.getWidth() > 0 ? parent.getWidth() - insets.left - insets.right
                : minCellWidth * 4 + hgap * 3;
        return new Dimension(width + insets.left + insets.right,
                layout(parent, width, false) + insets.top + insets.bottom);
    }

    @Override
    public Dimension minimumLayoutSize(Container parent) {
        return new Dimension(minCellWidth, 0);
    }

    @Override
    public void layoutContainer(Container parent) {
        final Insets insets = parent.getInsets();
        layout(parent, parent.getWidth() - insets.left - insets.right, true);
    }

    private int layout(Container parent, int width, boolean apply) {
        final Insets insets = parent.getInsets();
        final int columns = columnsFor(width);
        final int cellWidth = (width - hgap * (columns - 1)) / columns;
        int y = insets.top;
        int index = 0;
        final Component[] children = visible(parent);
        while (index < children.length) {
            int rowHeight = 0;
            for (int column = 0; column < columns && index + column < children.length; column++) {
                rowHeight = Math.max(rowHeight, children[index + column].getPreferredSize().height);
            }
            for (int column = 0; column < columns && index < children.length; column++, index++) {
                if (apply) {
                    children[index].setBounds(insets.left + column * (cellWidth + hgap), y, cellWidth, rowHeight);
                }
            }
            y += rowHeight + vgap;
        }
        return Math.max(0, y - vgap - insets.top);
    }

    private static Component[] visible(Container parent) {
        return java.util.Arrays.stream(parent.getComponents()).filter(Component::isVisible)
                .toArray(Component[]::new);
    }
}
