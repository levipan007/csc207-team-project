package view.accounts;

import interface_adapter.accounts.edit_profile.EditProfileController;
import interface_adapter.accounts.edit_truck.EditTruckController;
import interface_adapter.accounts.logged_in.LoggedInState;
import interface_adapter.accounts.logged_in.LoggedInViewModel;
import interface_adapter.accounts.logged_in.LoggedInViewModelListener;
import interface_adapter.accounts.logout.LogoutController;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextField;
import view.theme.Fields;
import view.theme.Page;
import view.theme.PillButton;
import view.theme.Theme;

/**
 * The "Settings" tab (like LoggedInView in ca-login): shows who is logged in,
 * lets the owner edit their profile and their truck, and log out.
 */
public class SettingsView extends JPanel implements LoggedInViewModelListener {
    private final LoggedInViewModel viewModel;
    private final JLabel ownerLabel = new JLabel();
    private final JTextField displayNameField = field("settings.displayName");
    private final JTextField emailField = field("settings.email");
    private final JTextField truckNameField = field("settings.truckName");
    private final JTextField cuisineField = field("settings.cuisine");
    private final JLabel messageLabel = new JLabel(" ");

    /** @param logoutController null in development mode, where there is nobody to log out */
    public SettingsView(LoggedInViewModel viewModel, EditProfileController editProfileController,
                        EditTruckController editTruckController, LogoutController logoutController) {
        super(new BorderLayout());
        this.viewModel = viewModel;
        viewModel.addListener(this);
        setBackground(Theme.BG_CANVAS);
        setBorder(BorderFactory.createEmptyBorder(24, 24, 24, 24));
        ownerLabel.setName("settings.owner");
        messageLabel.setName("settings.message");
        Page.subtitle(ownerLabel);

        JButton saveProfileButton = new PillButton("Save profile", PillButton.Style.PRIMARY);
        saveProfileButton.setName("settings.saveProfile");
        saveProfileButton.addActionListener(event -> editProfileController.execute(displayNameField.getText(),
                emailField.getText()));

        JButton saveTruckButton = new PillButton("Save truck", PillButton.Style.PRIMARY);
        saveTruckButton.setName("settings.saveTruck");
        saveTruckButton.addActionListener(event -> editTruckController.execute(truckNameField.getText(),
                cuisineField.getText()));

        // A readable width, and a height that follows the content (the owner line and
        // the message fill in after this runs).
        JPanel content = new JPanel() {
            @Override
            public Dimension getPreferredSize() {
                // Up to 1000px wide, narrower when the window is, so neither card is cut off.
                final int available = getParent() == null ? 0 : getParent().getWidth();
                return new Dimension(available > 0 ? Math.min(1000, available) : 1000,
                        super.getPreferredSize().height);
            }
        };
        content.setOpaque(false);
        content.setLayout(new BoxLayout(content, BoxLayout.Y_AXIS));
        content.add(column(Page.header("Settings", ownerLabel)));
        content.add(Box.createVerticalStrut(20));
        // The two cards side by side, each half the width.
        JPanel cards = new JPanel(new GridLayout(1, 2, 16, 0));
        cards.setOpaque(false);
        cards.add(section("Your profile", labelled("Your name", displayNameField),
                labelled("Email (optional)", emailField), saveProfileButton));
        cards.add(section("Your truck", labelled("Truck name", truckNameField),
                labelled("Cuisine (optional)", cuisineField), saveTruckButton));
        content.add(column(cards));
        content.add(Box.createVerticalStrut(12));
        messageLabel.setFont(Theme.medium(14));
        content.add(column(messageLabel));
        if (logoutController != null) {
            JButton logOutButton = new PillButton("Log out", PillButton.Style.DANGER);
            logOutButton.setName("settings.logout");
            logOutButton.addActionListener(event -> logoutController.execute(viewModel.getState().getUsername()));
            content.add(Box.createVerticalStrut(12));
            JPanel logOutRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
            logOutRow.setOpaque(false);
            logOutRow.add(logOutButton);
            content.add(column(logOutRow));
        }
        // Keep the forms a readable width at the top left, however big the window is.
        JPanel holder = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        holder.setOpaque(false);
        holder.add(content);
        add(holder, BorderLayout.NORTH);
        stateChanged();
    }

    /** A white card: its title, two labelled fields side by side, and its save button. */
    private static JComponent section(String title, JComponent left, JComponent right, JButton save) {
        JPanel card = Page.card(new BorderLayout(0, 14));
        card.setBorder(BorderFactory.createEmptyBorder(20, 20, 20, 20));
        JLabel heading = new JLabel(title);
        heading.setFont(Theme.semibold(16));
        heading.setForeground(Theme.TEXT_PRIMARY);
        card.add(heading, BorderLayout.NORTH);
        JPanel fields = new JPanel(new GridLayout(1, 2, 16, 0));
        fields.setOpaque(false);
        fields.add(left);
        fields.add(right);
        card.add(fields, BorderLayout.CENTER);
        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
        actions.setOpaque(false);
        actions.add(save);
        card.add(actions, BorderLayout.SOUTH);
        return card;
    }

    private static JComponent labelled(String text, JComponent field) {
        JPanel stack = new JPanel(new BorderLayout(0, 6));
        stack.setOpaque(false);
        stack.add(Fields.label(text), BorderLayout.NORTH);
        stack.add(field, BorderLayout.CENTER);
        return stack;
    }

    private static JComponent column(JComponent component) {
        component.setAlignmentX(Component.LEFT_ALIGNMENT);
        return component;
    }

    @Override
    public void stateChanged() {
        LoggedInState state = viewModel.getState();
        ownerLabel.setText("Logged in as: " + state.getDisplayName());
        // After a failed save, keep what the owner typed so they can fix it.
        // After a successful save, only refresh the form that was saved, so unsaved
        // changes in the other form are not lost.
        if (!state.isError()) {
            String part = state.getChangedPart();
            if (LoggedInState.ALL.equals(part) || LoggedInState.PROFILE.equals(part)) {
                displayNameField.setText(state.getDisplayName());
                emailField.setText(state.getEmail());
            }
            if (LoggedInState.ALL.equals(part) || LoggedInState.TRUCK.equals(part)) {
                truckNameField.setText(state.getTruckName());
                cuisineField.setText(state.getCuisine());
            }
        }
        messageLabel.setText(state.getMessage().isEmpty() ? " " : state.getMessage());
        messageLabel.setForeground(state.isError() ? Theme.TEXT_DANGER : Theme.TEXT_SUCCESS);
    }

    private static JTextField field(String name) {
        JTextField field = Fields.style(new JTextField(18));
        field.setName(name);
        return field;
    }
}
