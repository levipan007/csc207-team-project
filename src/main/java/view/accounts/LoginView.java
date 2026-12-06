package view.accounts;

import interface_adapter.accounts.login.LoginController;
import interface_adapter.accounts.login.LoginState;
import interface_adapter.accounts.login.LoginViewModel;
import interface_adapter.accounts.login.LoginViewModelListener;
import java.awt.Color;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;

/** The login screen: username, password, and a link to create an account. */
public class LoginView extends JPanel implements LoginViewModelListener {
    private final LoginViewModel viewModel;
    private final JTextField usernameField = new JTextField(18);
    private final JPasswordField passwordField = new JPasswordField(18);
    private final JLabel messageLabel = new JLabel(" ");

    public LoginView(LoginViewModel viewModel, LoginController loginController) {
        super(new GridBagLayout());
        this.viewModel = viewModel;
        viewModel.addListener(this);

        usernameField.setName("login.username");
        passwordField.setName("login.password");
        messageLabel.setName("login.message");

        JButton logInButton = new JButton("Log in");
        logInButton.setName("login.submit");
        logInButton.addActionListener(event -> loginController.execute(usernameField.getText(),
                new String(passwordField.getPassword())));
        // Pressing Enter in the password box also logs in.
        passwordField.addActionListener(event -> logInButton.doClick());

        JButton signUpButton = new JButton("Create an account");
        signUpButton.setName("login.toSignUp");
        signUpButton.addActionListener(event -> loginController.switchToSignUpView());

        JPanel form = new JPanel(new GridLayout(0, 1, 6, 6));
        form.setBorder(BorderFactory.createEmptyBorder(16, 16, 16, 16));
        JLabel title = new JLabel("TruckTrack - Log in");
        title.setFont(title.getFont().deriveFont(18f));
        form.add(title);
        form.add(new JLabel("Username"));
        form.add(usernameField);
        form.add(new JLabel("Password"));
        form.add(passwordField);
        form.add(messageLabel);
        form.add(logInButton);
        form.add(signUpButton);
        add(form);
    }

    @Override
    public void stateChanged() {
        LoginState state = viewModel.getState();
        // Never keep a typed password around.
        passwordField.setText("");
        if (!state.isError()) {
            // After signing up or logging out the username is filled in;
            // after logging in the state is empty, so the form is cleared.
            usernameField.setText(state.getUsername());
        }
        messageLabel.setText(state.getMessage().isEmpty() ? " " : state.getMessage());
        messageLabel.setForeground(state.isError() ? Color.RED.darker() : new Color(0, 120, 0));
    }
}
