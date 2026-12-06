package view.accounts;

import interface_adapter.accounts.edit_profile.EditProfileController;
import interface_adapter.accounts.edit_truck.EditTruckController;
import interface_adapter.accounts.logged_in.LoggedInState;
import interface_adapter.accounts.logged_in.LoggedInViewModel;
import interface_adapter.accounts.logged_in.LoggedInViewModelListener;
import interface_adapter.accounts.logout.LogoutController;
import java.awt.Color;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import javax.swing.BorderFactory;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextField;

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
        super(new FlowLayout(FlowLayout.LEFT));
        this.viewModel = viewModel;
        viewModel.addListener(this);
        ownerLabel.setName("settings.owner");
        messageLabel.setName("settings.message");

        JButton saveProfileButton = new JButton("Save profile");
        saveProfileButton.setName("settings.saveProfile");
        saveProfileButton.addActionListener(event -> editProfileController.execute(displayNameField.getText(),
                emailField.getText()));

        JButton saveTruckButton = new JButton("Save truck");
        saveTruckButton.setName("settings.saveTruck");
        saveTruckButton.addActionListener(event -> editTruckController.execute(truckNameField.getText(),
                cuisineField.getText()));

        JPanel profile = new JPanel(new GridLayout(0, 2, 8, 6));
        profile.setBorder(BorderFactory.createTitledBorder("Your profile"));
        profile.add(new JLabel("Your name"));
        profile.add(displayNameField);
        profile.add(new JLabel("Email (optional)"));
        profile.add(emailField);
        profile.add(new JLabel(""));
        profile.add(saveProfileButton);

        JPanel truck = new JPanel(new GridLayout(0, 2, 8, 6));
        truck.setBorder(BorderFactory.createTitledBorder("Your truck"));
        truck.add(new JLabel("Truck name"));
        truck.add(truckNameField);
        truck.add(new JLabel("Cuisine (optional)"));
        truck.add(cuisineField);
        truck.add(new JLabel(""));
        truck.add(saveTruckButton);

        JPanel content = new JPanel();
        content.setLayout(new BoxLayout(content, BoxLayout.Y_AXIS));
        content.setBorder(BorderFactory.createEmptyBorder(16, 16, 16, 16));
        content.add(ownerLabel);
        content.add(profile);
        content.add(truck);
        content.add(messageLabel);
        if (logoutController != null) {
            JButton logOutButton = new JButton("Log out");
            logOutButton.setName("settings.logout");
            logOutButton.addActionListener(event -> logoutController.execute(viewModel.getState().getUsername()));
            content.add(logOutButton);
        }
        add(content);
        stateChanged();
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
        messageLabel.setForeground(state.isError() ? Color.RED.darker() : new Color(0, 120, 0));
    }

    private static JTextField field(String name) {
        JTextField field = new JTextField(18);
        field.setName(name);
        return field;
    }
}
