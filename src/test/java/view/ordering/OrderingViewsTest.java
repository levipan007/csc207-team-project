package view.ordering;

import java.awt.Component;
import java.awt.Container;
import java.util.Arrays;
import javax.swing.JLabel;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.assertEquals;

class OrderingViewsTest {
    @Test
    void itemLinesSplitQuantityNameAndNote() {
        assertEquals(Arrays.asList("2", "Burger", "No onions"), texts(OrderLine.fromItemLine("2 × Burger (No onions)")));
        assertEquals(Arrays.asList("1", "Tacos (3)"), texts(OrderLine.fromItemLine("1 × Tacos (3)")));
        assertEquals(Arrays.asList("1", "Mystery"), texts(OrderLine.fromItemLine("Mystery")));
    }

    private static java.util.List<String> texts(Container root) {
        final java.util.List<String> result = new java.util.ArrayList<>();
        for (Component component : root.getComponents()) {
            if (component instanceof JLabel) {
                result.add(((JLabel) component).getText());
            }
            else if (component instanceof Container) {
                result.addAll(texts((Container) component));
            }
        }
        return result;
    }
}
