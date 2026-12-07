package app;

import java.awt.Component;
import java.awt.Container;
import java.nio.file.Path;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTabbedPane;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import view.accounts.LoginView;
import view.accounts.SignUpView;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Signs up, logs in and logs out through the real screens. */
class LoginFlowTest {
    @TempDir
    Path directory;

    @Test
    void signUpThenLogInOpensTheTabsAndLogOutGoesBack() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            JPanel root = new AppBuilder(directory, "unused", ignored -> true).buildWithLogin();
            assertNull(findOrNull(root, JTabbedPane.class));

            find(root, "login.toSignUp", JButton.class).doClick();
            text(root, "signUp.username", "Talha");
            password(root, "signUp.password", "secret123");
            password(root, "signUp.repeatPassword", "secret123");
            text(root, "signUp.displayName", "Talha");
            text(root, "signUp.truckName", "Taco Time");
            find(root, "signUp.submit", JButton.class).doClick();
            assertEquals("talha", find(root, "login.username", JTextField.class).getText());

            password(root, "login.password", "wrongpass");
            find(root, "login.submit", JButton.class).doClick();
            assertEquals("Wrong username or password.", find(root, "login.message", JLabel.class).getText());
            assertNull(findOrNull(root, JTabbedPane.class));

            password(root, "login.password", "secret123");
            find(root, "login.submit", JButton.class).doClick();
            JTabbedPane tabs = findOrNull(root, JTabbedPane.class);
            assertNotNull(tabs);
            assertTrue(tabs.isVisible());
            assertFalse(findOrNull(root, LoginView.class).isVisible());
            assertEquals("Taco Time", find(tabs, "settings.truckName", JTextField.class).getText());

            text(tabs, "settings.displayName", "Talha Efe");
            text(tabs, "settings.email", "talha@mail.com");
            find(tabs, "settings.saveProfile", JButton.class).doClick();
            assertEquals("Profile saved.", find(tabs, "settings.message", JLabel.class).getText());
            assertEquals("Logged in as: Talha Efe", find(tabs, "settings.owner", JLabel.class).getText());

            text(tabs, "settings.truckName", " ");
            find(tabs, "settings.saveTruck", JButton.class).doClick();
            assertEquals("Truck name is required.", find(tabs, "settings.message", JLabel.class).getText());
            text(tabs, "settings.truckName", "Taco Palace");
            text(tabs, "settings.cuisine", "Mexican");
            assertEquals("Taco Time", find(root, "shell.truckName", JLabel.class).getText());
            find(tabs, "settings.saveTruck", JButton.class).doClick();
            assertEquals("Truck saved.", find(tabs, "settings.message", JLabel.class).getText());
            assertEquals("Taco Palace", find(root, "shell.truckName", JLabel.class).getText(),
                    "The app bar shows the new name without logging in again.");

            find(tabs, "settings.logout", JButton.class).doClick();
            assertNull(findOrNull(root, JTabbedPane.class));
            assertEquals("You have logged out.", find(root, "login.message", JLabel.class).getText());
        });
    }

    @Test
    void savingOneSettingsFormKeepsUnsavedChangesInTheOther() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            JPanel root = new AppBuilder(directory, "unused", ignored -> true).buildWithLogin();
            find(root, "login.toSignUp", JButton.class).doClick();
            text(root, "signUp.username", "talha");
            password(root, "signUp.password", "secret123");
            password(root, "signUp.repeatPassword", "secret123");
            text(root, "signUp.displayName", "Talha");
            text(root, "signUp.truckName", "Taco Time");
            find(root, "signUp.submit", JButton.class).doClick();
            password(root, "login.password", "secret123");
            find(root, "login.submit", JButton.class).doClick();
            JTabbedPane tabs = findOrNull(root, JTabbedPane.class);

            // Change both forms, then save only the profile.
            text(tabs, "settings.displayName", "Talha Efe");
            text(tabs, "settings.truckName", "Taco Palace");
            find(tabs, "settings.saveProfile", JButton.class).doClick();
            assertEquals("Profile saved.", find(tabs, "settings.message", JLabel.class).getText());
            assertEquals("Taco Palace", find(tabs, "settings.truckName", JTextField.class).getText());

            // Now the other way around: change both, save only the truck.
            text(tabs, "settings.email", "talha@mail.com");
            find(tabs, "settings.saveTruck", JButton.class).doClick();
            assertEquals("Truck saved.", find(tabs, "settings.message", JLabel.class).getText());
            assertEquals("talha@mail.com", find(tabs, "settings.email", JTextField.class).getText());
            assertEquals("Taco Palace", find(tabs, "settings.truckName", JTextField.class).getText());
            assertEquals("Talha Efe", find(tabs, "settings.displayName", JTextField.class).getText());

            // Logging out and back in shows what was actually saved, in both forms.
            find(tabs, "settings.logout", JButton.class).doClick();
            password(root, "login.password", "secret123");
            find(root, "login.submit", JButton.class).doClick();
            tabs = findOrNull(root, JTabbedPane.class);
            assertEquals("Talha Efe", find(tabs, "settings.displayName", JTextField.class).getText());
            assertEquals("", find(tabs, "settings.email", JTextField.class).getText());
            assertEquals("Taco Palace", find(tabs, "settings.truckName", JTextField.class).getText());
        });
    }

    @Test
    void signUpErrorsStayOnTheSignUpScreen() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            JPanel root = new AppBuilder(directory, "unused", ignored -> true).buildWithLogin();
            find(root, "login.toSignUp", JButton.class).doClick();
            text(root, "signUp.username", "talha");
            password(root, "signUp.password", "short");
            password(root, "signUp.repeatPassword", "short");
            text(root, "signUp.displayName", "Talha");
            text(root, "signUp.truckName", "Taco Time");
            find(root, "signUp.submit", JButton.class).doClick();
            assertEquals("Password must be at least 8 characters.",
                    find(root, "signUp.message", JLabel.class).getText());
            assertEquals("talha", find(root, "signUp.username", JTextField.class).getText());

            find(root, "signUp.back", JButton.class).doClick();
            assertEquals("", find(root, "signUp.username", JTextField.class).getText());
            assertTrue(findOrNull(root, LoginView.class).isVisible());
            assertFalse(findOrNull(root, SignUpView.class).isVisible());
        });
    }

    private static void text(Container root, String name, String value) {
        find(root, name, JTextField.class).setText(value);
    }

    private static void password(Container root, String name, String value) {
        find(root, name, JPasswordField.class).setText(value);
    }

    private static <T extends Component> T find(Container root, String name, Class<T> type) {
        T found = findQuietly(root, name, type);
        if (found == null) {
            throw new AssertionError("No component named " + name);
        }
        return found;
    }

    private static <T extends Component> T findQuietly(Container root, String name, Class<T> type) {
        for (Component child : root.getComponents()) {
            if (type.isInstance(child) && name.equals(child.getName())) {
                return type.cast(child);
            }
            if (child instanceof Container) {
                T found = findQuietly((Container) child, name, type);
                if (found != null) {
                    return found;
                }
            }
        }
        return null;
    }

    private static <T extends Component> T findOrNull(Container root, Class<T> type) {
        for (Component child : root.getComponents()) {
            if (type.isInstance(child)) {
                return type.cast(child);
            }
            if (child instanceof Container) {
                T found = findOrNull((Container) child, type);
                if (found != null) {
                    return found;
                }
            }
        }
        return null;
    }
}
