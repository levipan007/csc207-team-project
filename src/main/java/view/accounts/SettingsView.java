package view.accounts;

import interface_adapter.accounts.logged_in.LoggedInState;
import interface_adapter.accounts.logged_in.LoggedInViewModel;
import interface_adapter.accounts.logged_in.LoggedInViewModelListener;
import interface_adapter.accounts.logout.LogoutController;
import java.awt.FlowLayout;
import javax.swing.BorderFactory;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;

/**
 * The "Settings" tab (like LoggedInView in ca-login). For now it shows who is
 * logged in and has a log out button. Editing the profile and the truck comes next.
 */
public class SettingsView extends JPanel implements LoggedInViewModelListener {
    private final LoggedInViewModel viewModel;
    private final JLabel ownerLabel = new JLabel();
    private final JLabel truckLabel = new JLabel();

    /** @param logoutController null in development mode, where there is nobody to log out */
    public SettingsView(LoggedInViewModel viewModel, LogoutController logoutController) {
        super(new FlowLayout(FlowLayout.LEFT));
        this.viewModel = viewModel;
        viewModel.addListener(this);
        ownerLabel.setName("settings.owner");
        truckLabel.setName("settings.truck");

        JPanel content = new JPanel();
        content.setLayout(new BoxLayout(content, BoxLayout.Y_AXIS));
        content.setBorder(BorderFactory.createEmptyBorder(16, 16, 16, 16));
        content.add(ownerLabel);
        content.add(truckLabel);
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
        truckLabel.setText("Truck: " + state.getTruckName());
    }
}
