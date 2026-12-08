package view.theme;

import java.awt.Component;
import java.awt.Container;
import java.awt.event.MouseWheelEvent;
import javax.swing.BoxLayout;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.SwingUtilities;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class FieldsTest {
    @Test
    void passwordFieldsHideTypingWithADotTheFontHas() {
        final javax.swing.JPasswordField field = Fields.style(new javax.swing.JPasswordField());
        field.setEchoChar('\u25CF');
        Fields.style(field);
        assertEquals('\u2022', field.getEchoChar());
        assertTrue(field.getFont().canDisplay(field.getEchoChar()));
    }

    @Test
    void theWheelOverAShortTextBoxScrollsTheFormAndALongOneScrollsItselfFirst() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            final JTextArea area = new JTextArea();
            final JScrollPane box = Fields.area(area, 80);
            final JPanel form = new JPanel();
            form.setLayout(new BoxLayout(form, BoxLayout.Y_AXIS));
            form.add(box);
            form.add(javax.swing.Box.createVerticalStrut(2000));
            final JScrollPane outer = new JScrollPane(form);
            outer.setSize(300, 400);
            layout(outer);

            wheel(box, 3);
            assertTrue(outer.getVerticalScrollBar().getValue() > 0, "the form scrolled under the box");

            outer.getVerticalScrollBar().setValue(0);
            area.setText("line\n".repeat(40));
            layout(outer);
            wheel(box, 3);
            assertTrue(box.getVerticalScrollBar().getValue() > 0, "a full box scrolls its own text");
            assertEquals(0, outer.getVerticalScrollBar().getValue(), "and the form stays put");
        });
    }

    private static void wheel(Component target, int clicks) {
        target.dispatchEvent(new MouseWheelEvent(target, MouseWheelEvent.MOUSE_WHEEL, 0, 0, 10, 10, 0, false,
                MouseWheelEvent.WHEEL_UNIT_SCROLL, 3, clicks));
    }

    private static void layout(Container container) {
        container.doLayout();
        for (Component child : container.getComponents()) {
            if (child instanceof Container) {
                layout((Container) child);
            }
        }
    }
}
