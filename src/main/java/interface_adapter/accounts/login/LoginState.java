package interface_adapter.accounts.login;

/** What the login screen shows. */
public class LoginState {
    private String username = "";
    private String message = "";
    private boolean error;

    public String getUsername() {
        return username;
    }

    public void setUsername(String username) {
        this.username = username == null ? "" : username;
    }

    public String getMessage() {
        return message;
    }

    public boolean isError() {
        return error;
    }

    /** A normal message, e.g. "Account created". */
    public void setMessage(String message) {
        this.message = message == null ? "" : message;
        this.error = false;
    }

    public void setLoginError(String loginError) {
        this.message = loginError == null ? "" : loginError;
        this.error = true;
    }
}
