package view.accounts;

import interface_adapter.accounts.sign_up.SignUpController;
import interface_adapter.accounts.sign_up.SignUpState;
import interface_adapter.accounts.sign_up.SignUpViewModel;
import interface_adapter.accounts.sign_up.SignUpViewModelListener;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;

/** The sign up screen: the owner's account and their truck in one form. */
public class SignUpView extends JPanel implements SignUpViewModelListener {
    private final SignUpViewModel viewModel;
    private final JTextField usernameField = field("signUp.username");
    private final JPasswordField passwordField = passwordField("signUp.password");
    private final JPasswordField repeatPasswordField = passwordField("signUp.repeatPassword");
    private final JTextField displayNameField = field("signUp.displayName");
    private final JTextField emailField = field("signUp.email");
    private final JTextField truckNameField = field("signUp.truckName");
    private final JTextField cuisineField = field("signUp.cuisine");
    private final JLabel messageLabel = new JLabel(" ");

    public SignUpView(SignUpViewModel viewModel, SignUpController signUpController) {
        super(new GridBagLayout());
        this.viewModel = viewModel;
        viewModel.addListener(this);
        messageLabel.setName("signUp.message");

        JPanel fields = new JPanel(new GridLayout(0, 2, 8, 6));
        fields.add(new JLabel("Username"));
        fields.add(usernameField);
        fields.add(new JLabel("Password (8+ characters)"));
        fields.add(passwordField);
        fields.add(new JLabel("Repeat password"));
        fields.add(repeatPasswordField);
        fields.add(new JLabel("Your name"));
        fields.add(displayNameField);
        fields.add(new JLabel("Email (optional)"));
        fields.add(emailField);
        fields.add(new JLabel("Truck name"));
        fields.add(truckNameField);
        fields.add(new JLabel("Cuisine (optional)"));
        fields.add(cuisineField);

        JButton createButton = new JButton("Create account");
        createButton.setName("signUp.submit");
        createButton.addActionListener(event -> signUpController.execute(usernameField.getText(),
                new String(passwordField.getPassword()), new String(repeatPasswordField.getPassword()),
                displayNameField.getText(), emailField.getText(), truckNameField.getText(),
                cuisineField.getText()));

        JButton backButton = new JButton("Back to log in");
        backButton.setName("signUp.back");
        backButton.addActionListener(event -> signUpController.switchToLoginView());

        JPanel buttons = new JPanel(new GridLayout(1, 2, 8, 0));
        buttons.add(backButton);
        buttons.add(createButton);

        JLabel title = new JLabel("Create your TruckTrack account");
        title.setFont(title.getFont().deriveFont(18f));

        JPanel bottom = new JPanel(new BorderLayout(0, 6));
        bottom.add(messageLabel, BorderLayout.NORTH);
        bottom.add(buttons, BorderLayout.SOUTH);

        JPanel form = new JPanel(new BorderLayout(0, 10));
        form.setBorder(BorderFactory.createEmptyBorder(16, 16, 16, 16));
        form.add(title, BorderLayout.NORTH);
        form.add(fields, BorderLayout.CENTER);
        form.add(bottom, BorderLayout.SOUTH);
        add(form);
    }

    @Override
    public void stateChanged() {
        SignUpState state = viewModel.getState();
        if (state.getSignUpError().isEmpty()) {
            // A new empty state: signed up or went back, so start empty next time.
            clearFields();
            return;
        }
        // Never leave typed passwords around after a failed attempt.
        passwordField.setText("");
        repeatPasswordField.setText("");
        messageLabel.setText(state.getSignUpError());
        messageLabel.setForeground(Color.RED.darker());
    }

    private void clearFields() {
        usernameField.setText("");
        passwordField.setText("");
        repeatPasswordField.setText("");
        displayNameField.setText("");
        emailField.setText("");
        truckNameField.setText("");
        cuisineField.setText("");
        messageLabel.setText(" ");
    }

    private static JTextField field(String name) {
        JTextField field = new JTextField(18);
        field.setName(name);
        return field;
    }

    private static JPasswordField passwordField(String name) {
        JPasswordField field = new JPasswordField(18);
        field.setName(name);
        return field;
    }
}
