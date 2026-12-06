package use_case.accounts.sign_up;

/** What the owner typed on the sign up screen. */
public class SignUpInputData {
    private final String username;
    private final String password;
    private final String repeatPassword;
    private final String displayName;
    private final String email;
    private final String truckName;
    private final String cuisine;

    public SignUpInputData(String username, String password, String repeatPassword, String displayName,
                           String email, String truckName, String cuisine) {
        this.username = username;
        this.password = password;
        this.repeatPassword = repeatPassword;
        this.displayName = displayName;
        this.email = email;
        this.truckName = truckName;
        this.cuisine = cuisine;
    }

    public String getUsername() {
        return username;
    }

    public String getPassword() {
        return password;
    }

    public String getRepeatPassword() {
        return repeatPassword;
    }

    public String getDisplayName() {
        return displayName;
    }

    public String getEmail() {
        return email;
    }

    public String getTruckName() {
        return truckName;
    }

    public String getCuisine() {
        return cuisine;
    }
}
