package use_case.accounts.logout;

/** Who just logged out, so the login screen can fill in their username. */
public class LogoutOutputData {
    private final String username;

    public LogoutOutputData(String username) {
        this.username = username;
    }

    public String getUsername() {
        return username;
    }
}
