package view.shell;

import java.awt.BasicStroke;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.RenderingHints;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTabbedPane;
import javax.swing.SwingConstants;
import javax.swing.plaf.basic.BasicTabbedPaneUI;
import view.theme.Overlay;
import view.theme.RoundedPanel;
import view.theme.Theme;
import view.theme.TruckLogo;

/**
 * The window chrome from the Figma "App bar": logo, the live tabs and the
 * profile menu. Screens stay in the given {@link JTabbedPane} (with its tab strip
 * hidden), so each module's tab listeners keep working.
 */
public final class AppShell extends JPanel {
    /** Tabs shown in the app bar; every other tab opens from the profile menu. */
    public static final List<String> LIVE_TABS = Arrays.asList("Menu", "New order", "Cooking");

    private final JTabbedPane screens;
    private final List<TabLabel> tabLabels = new ArrayList<>();
    private final Runnable logOut;
    private Overlay profileMenu;
    private final JLabel truckNameLabel = new JLabel();

    public AppShell(JTabbedPane screens, String truckName, String startTab, Runnable logOut) {
        super(new BorderLayout());
        this.screens = Objects.requireNonNull(screens);
        this.logOut = Objects.requireNonNull(logOut);
        setBackground(Theme.BG_CANVAS);
        hideTabStrip(screens);
        add(buildAppBar(truckName), BorderLayout.NORTH);
        add(screens, BorderLayout.CENTER);
        // Screens can switch tabs themselves (e.g. Edit on a ticket); keep the bar in step.
        screens.addChangeListener(event -> highlight(selectedTitle()));
        show(startTab);
    }

    /** Shows a new truck name in the profile menu, e.g. after it is renamed in Settings. */
    public void setTruckName(String truckName) {
        truckNameLabel.setText(truckName);
    }

    /** Shows the screen whose tab has this title. */
    public void show(String title) {
        final int index = screens.indexOfTab(title);
        if (index >= 0) {
            screens.setSelectedIndex(index);
        }
        highlight(title);
    }

    private void highlight(String title) {
        for (TabLabel label : tabLabels) {
            label.setActive(label.title.equals(title));
        }
    }

    private String selectedTitle() {
        final int index = screens.getSelectedIndex();
        return index < 0 ? "" : screens.getTitleAt(index);
    }

    private JPanel buildAppBar(String truckName) {
        final JPanel bar = new JPanel(new BorderLayout());
        bar.setBackground(Theme.BG_SURFACE);
        bar.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, Theme.BORDER_DEFAULT),
                BorderFactory.createEmptyBorder(0, 24, 0, 24)));

        // One row: logo and tabs on the left, the profile menu on the right. The tabs
        // fill the bar's height, so the active underline sits on its bottom edge.
        final JPanel left = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        left.setOpaque(false);
        final JLabel logo = new JLabel(new TruckLogo(30));
        logo.getAccessibleContext().setAccessibleName("TruckTrack");
        logo.setBorder(BorderFactory.createEmptyBorder(0, 0, 0, 20));
        left.add(logo);
        for (String title : LIVE_TABS) {
            if (screens.indexOfTab(title) >= 0) {
                final TabLabel label = new TabLabel(title);
                tabLabels.add(label);
                left.add(label);
            }
        }
        bar.add(left, BorderLayout.WEST);
        bar.add(profileTrigger(truckName), BorderLayout.EAST);
        return bar;
    }

    private JComponent profileTrigger(String truckName) {
        final RoundedPanel trigger = new RoundedPanel(new FlowLayout(FlowLayout.LEFT, 8, 0), Theme.BG_SURFACE,
                Theme.BORDER_DEFAULT, Theme.RADIUS_FULL);
        trigger.setName("shell.profile");
        trigger.setBorder(BorderFactory.createEmptyBorder(4, 4, 4, 2));
        trigger.add(new Avatar());
        truckNameLabel.setName("shell.truckName");
        truckNameLabel.setText(truckName);
        truckNameLabel.setFont(Theme.medium(13));
        truckNameLabel.setForeground(Theme.TEXT_SECONDARY);
        trigger.add(truckNameLabel);
        trigger.add(new Chevron());
        trigger.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        trigger.addMouseListener(new MouseAdapter() {
            @Override
            public void mousePressed(MouseEvent event) {
                if (profileMenu != null && profileMenu.isOpen()) {
                    closeProfileMenu();
                }
                else {
                    profileMenu = Overlay.dropdown(trigger, profileMenu());
                }
            }
        });
        // Centred vertically in the bar.
        final JPanel wrapper = new JPanel(new GridBagLayout());
        wrapper.setOpaque(false);
        wrapper.add(trigger);
        return wrapper;
    }

    private void closeProfileMenu() {
        if (profileMenu != null) {
            profileMenu.close();
            profileMenu = null;
        }
    }

    /** The profile dropdown: the screens that aren't in the app bar, then Log out. */
    private JComponent profileMenu() {
        final RoundedPanel card = new RoundedPanel(null, Theme.BG_SURFACE, Theme.BORDER_DEFAULT, Theme.RADIUS_LG);
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
        card.setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));
        for (int index = 0; index < screens.getTabCount(); index++) {
            final String title = screens.getTitleAt(index);
            if (!LIVE_TABS.contains(title)) {
                card.add(menuItem(title, Theme.TEXT_PRIMARY, () -> {
                    closeProfileMenu();
                    show(title);
                }));
            }
        }
        final JPanel divider = new JPanel();
        divider.setBackground(Theme.BORDER_DEFAULT);
        divider.setMaximumSize(new Dimension(Integer.MAX_VALUE, 1));
        divider.setPreferredSize(new Dimension(202, 1));
        card.add(Box.createVerticalStrut(2));
        card.add(divider);
        card.add(Box.createVerticalStrut(2));
        card.add(menuItem("Log out", Theme.TEXT_DANGER, () -> {
            closeProfileMenu();
            logOut.run();
        }));
        card.setName("shell.menu");
        return card;
    }

    private static JComponent menuItem(String text, Color color, Runnable action) {
        final RoundedPanel item = new RoundedPanel(new BorderLayout(), null, null, Theme.RADIUS_SM);
        item.setName("shell.menu." + text);
        item.setBorder(BorderFactory.createEmptyBorder(10, 12, 10, 12));
        item.setPreferredSize(new Dimension(204, 40));
        item.setMaximumSize(new Dimension(Integer.MAX_VALUE, 40));
        item.setAlignmentX(Component.LEFT_ALIGNMENT);
        final JLabel label = new JLabel(text);
        label.setFont(Theme.medium(14));
        label.setForeground(color);
        item.add(label, BorderLayout.CENTER);
        item.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        item.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseEntered(MouseEvent event) {
                item.setFill(Theme.BG_SUBTLE);
            }

            @Override
            public void mouseExited(MouseEvent event) {
                item.setFill(null);
            }

            @Override
            public void mouseReleased(MouseEvent event) {
                item.setFill(null);
                action.run();
            }
        });
        return item;
    }

    private static void hideTabStrip(JTabbedPane tabs) {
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

    /** Tab/Active and Tab/Default: medium label with an accent underline when active. */
    private final class TabLabel extends JLabel {
        private final String title;
        private boolean active;

        TabLabel(String title) {
            super(title, SwingConstants.CENTER);
            this.title = title;
            setName("shell.tab." + title);
            setBorder(BorderFactory.createEmptyBorder(18, 14, 18, 14));
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            setActive(false);
            // On press rather than click: Swing drops a click if the pointer moves even a
            // pixel between press and release, which happens a lot on a trackpad.
            addMouseListener(new MouseAdapter() {
                @Override
                public void mousePressed(MouseEvent event) {
                    AppShell.this.show(title);
                }
            });
        }

        void setActive(boolean value) {
            active = value;
            setFont(value ? Theme.semibold(14) : Theme.medium(14));
            setForeground(value ? Theme.TEXT_PRIMARY : Theme.TEXT_SECONDARY);
            repaint();
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            super.paintComponent(graphics);
            if (active) {
                graphics.setColor(Theme.BORDER_ACCENT);
                graphics.fillRect(0, getHeight() - 2, getWidth(), 2);
            }
        }
    }

    private static final class Avatar extends JComponent {
        Avatar() {
            setPreferredSize(new Dimension(28, 28));
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            final Graphics2D g = (Graphics2D) graphics.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setColor(Theme.BG_PLACEHOLDER);
            g.fillOval(0, 0, 28, 28);
            g.dispose();
        }
    }

    private static final class Chevron extends JComponent {
        Chevron() {
            setPreferredSize(new Dimension(22, 28));
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            final Graphics2D g = (Graphics2D) graphics.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setColor(Theme.TEXT_SECONDARY);
            g.setStroke(new BasicStroke(1.6f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            final int cx = 8;
            final int cy = getHeight() / 2;
            g.drawPolyline(new int[] {cx - 4, cx, cx + 4}, new int[] {cy - 2, cy + 2, cy - 2}, 3);
            g.dispose();
        }
    }
}
