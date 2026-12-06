package use_case.accounts.sign_up;

/** The new account, sent to the presenter after a successful sign up. */
public class SignUpOutputData {
    private final String username;
    private final String truckName;

    public SignUpOutputData(String username, String truckName) {
        this.username = username;
        this.truckName = truckName;
    }

    public String getUsername() {
        return username;
    }

    public String getTruckName() {
        return truckName;
    }
}
