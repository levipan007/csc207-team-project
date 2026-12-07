package view.accounts;

import interface_adapter.accounts.sign_up.SignUpController;
import interface_adapter.accounts.sign_up.SignUpState;
import interface_adapter.accounts.sign_up.SignUpViewModel;
import interface_adapter.accounts.sign_up.SignUpViewModelListener;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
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
        messageLabel.setFont(Theme.medium(13));
        setBackground(Theme.BG_CANVAS);

        JPanel fields = new JPanel();
        fields.setOpaque(false);
        fields.setLayout(new BoxLayout(fields, BoxLayout.Y_AXIS));
        fields.add(section("Your account"));
        fields.add(Box.createVerticalStrut(10));
        fields.add(pair(labelled("Username", usernameField), labelled("Your name", displayNameField)));
        fields.add(Box.createVerticalStrut(12));
        fields.add(pair(labelled("Password (8+ characters)", passwordField),
                labelled("Repeat password", repeatPasswordField)));
        fields.add(Box.createVerticalStrut(12));
        fields.add(pair(labelled("Email (optional)", emailField), new JPanel()));
        fields.add(Box.createVerticalStrut(24));
        fields.add(section("Your truck"));
        fields.add(Box.createVerticalStrut(10));
        fields.add(pair(labelled("Truck name", truckNameField), labelled("Cuisine (optional)", cuisineField)));

        JButton createButton = new PillButton("Create account", PillButton.Style.PRIMARY, 44);
        createButton.setName("signUp.submit");
        createButton.addActionListener(event -> signUpController.execute(usernameField.getText(),
                new String(passwordField.getPassword()), new String(repeatPasswordField.getPassword()),
                displayNameField.getText(), emailField.getText(), truckNameField.getText(),
                cuisineField.getText()));

        JButton backButton = new PillButton("Back to log in", PillButton.Style.SECONDARY, 44);
        backButton.setName("signUp.back");
        backButton.addActionListener(event -> signUpController.switchToLoginView());

        JPanel buttons = new JPanel(new GridLayout(1, 2, 12, 0));
        buttons.setOpaque(false);
        buttons.add(backButton);
        buttons.add(createButton);

        JLabel title = new JLabel("Create your account");
        title.setFont(Theme.bold(24));
        title.setForeground(Theme.TEXT_PRIMARY);
        JLabel subtitle = new JLabel("Set up your login and your truck. You can change these later in Settings.");
        subtitle.setFont(Theme.regular(14));
        subtitle.setForeground(Theme.TEXT_SECONDARY);
        JPanel titles = new JPanel(new BorderLayout(0, 4));
        titles.setOpaque(false);
        titles.add(title, BorderLayout.NORTH);
        titles.add(subtitle, BorderLayout.SOUTH);

        JPanel bottom = new JPanel(new BorderLayout(0, 12));
        bottom.setOpaque(false);
        bottom.add(messageLabel, BorderLayout.NORTH);
        bottom.add(buttons, BorderLayout.SOUTH);

        RoundedPanel form = new RoundedPanel(new BorderLayout(0, 24), Theme.BG_SURFACE, Theme.BORDER_DEFAULT,
                Theme.RADIUS_LG) {
            @Override
            public Dimension getPreferredSize() {
                return new Dimension(560, super.getPreferredSize().height);
            }
        };
        form.setBorder(BorderFactory.createEmptyBorder(32, 32, 32, 32));
        form.add(titles, BorderLayout.NORTH);
        form.add(fields, BorderLayout.CENTER);
        form.add(bottom, BorderLayout.SOUTH);
        add(form);
    }

    private static JComponent section(String text) {
        JLabel label = new JLabel(text);
        label.setFont(Theme.semibold(16));
        label.setForeground(Theme.TEXT_PRIMARY);
        label.setAlignmentX(Component.LEFT_ALIGNMENT);
        return label;
    }

    /** A label above its field. */
    private static JComponent labelled(String text, JComponent field) {
        JPanel stack = new JPanel(new BorderLayout(0, 6));
        stack.setOpaque(false);
        stack.add(Fields.label(text), BorderLayout.NORTH);
        stack.add(field, BorderLayout.CENTER);
        return stack;
    }

    /** Two labelled fields side by side. */
    private static JComponent pair(JComponent left, JComponent right) {
        right.setOpaque(false);
        JPanel row = new JPanel(new GridLayout(1, 2, 16, 0));
        row.setOpaque(false);
        row.add(left);
        row.add(right);
        row.setAlignmentX(Component.LEFT_ALIGNMENT);
        row.setMaximumSize(new Dimension(Integer.MAX_VALUE, row.getPreferredSize().height));
        return row;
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
        messageLabel.setForeground(Theme.TEXT_DANGER);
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
        JTextField field = Fields.style(new JTextField(18));
        field.setName(name);
        return field;
    }

    private static JPasswordField passwordField(String name) {
        JPasswordField field = Fields.style(new JPasswordField(18));
        field.setName(name);
        return field;
    }
}
