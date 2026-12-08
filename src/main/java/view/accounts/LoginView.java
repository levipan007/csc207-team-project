package view.accounts;

import interface_adapter.accounts.login.LoginController;
import interface_adapter.accounts.login.LoginState;
import interface_adapter.accounts.login.LoginViewModel;
import interface_adapter.accounts.login.LoginViewModelListener;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.GridBagLayout;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;
import view.theme.Fields;
import view.theme.PillButton;
import view.theme.RoundedPanel;
import view.theme.Theme;
import view.theme.TruckLogo;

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

        setBackground(Theme.BG_CANVAS);
        Fields.style(usernameField);
        Fields.style(passwordField);
        messageLabel.setFont(Theme.medium(13));

        JButton logInButton = new PillButton("Log in", PillButton.Style.PRIMARY, 44);
        logInButton.setName("login.submit");
        logInButton.addActionListener(event -> loginController.execute(usernameField.getText(),
                new String(passwordField.getPassword())));
        // Pressing Enter in the password box also logs in.
        passwordField.addActionListener(event -> logInButton.doClick());

        JButton signUpButton = new PillButton("Create an account", PillButton.Style.SECONDARY, 44);
        signUpButton.setName("login.toSignUp");
        signUpButton.addActionListener(event -> loginController.switchToSignUpView());

        RoundedPanel form = new RoundedPanel(null, Theme.BG_SURFACE, Theme.BORDER_DEFAULT, Theme.RADIUS_LG) {
            @Override
            public Dimension getPreferredSize() {
                return new Dimension(380, super.getPreferredSize().height);
            }
        };
        form.setLayout(new BoxLayout(form, BoxLayout.Y_AXIS));
        form.setBorder(BorderFactory.createEmptyBorder(32, 32, 32, 32));
        JLabel logo = new JLabel(new TruckLogo(40));
        logo.setHorizontalAlignment(JLabel.LEFT);
        form.add(row(logo));
        form.add(Box.createVerticalStrut(16));
        JLabel title = new JLabel("Welcome back");
        title.setFont(Theme.bold(24));
        title.setForeground(Theme.TEXT_PRIMARY);
        form.add(row(title));
        form.add(Box.createVerticalStrut(4));
        JLabel subtitle = new JLabel("Log in to TruckTrack to start taking orders.");
        subtitle.setFont(Theme.regular(14));
        subtitle.setForeground(Theme.TEXT_SECONDARY);
        form.add(row(subtitle));
        form.add(Box.createVerticalStrut(24));
        form.add(row(Fields.label("Username")));
        form.add(Box.createVerticalStrut(6));
        form.add(row(usernameField));
        form.add(Box.createVerticalStrut(14));
        form.add(row(Fields.label("Password")));
        form.add(Box.createVerticalStrut(6));
        form.add(row(passwordField));
        form.add(Box.createVerticalStrut(10));
        form.add(row(messageLabel));
        form.add(Box.createVerticalStrut(10));
        form.add(row(logInButton));
        form.add(Box.createVerticalStrut(10));
        form.add(row(signUpButton));
        add(form);
    }

    /** Lines a component up on the left and lets it fill the card's width. */
    private static JComponent row(JComponent component) {
        component.setAlignmentX(Component.LEFT_ALIGNMENT);
        component.setMaximumSize(new Dimension(Integer.MAX_VALUE, component.getPreferredSize().height));
        return component;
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
        messageLabel.setForeground(state.isError() ? Theme.TEXT_DANGER : Theme.TEXT_SUCCESS);
    }
}
