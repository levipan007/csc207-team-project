package interface_adapter.accounts.sign_up;

/** What the sign up screen shows. An empty error means a fresh, empty form. */
public class SignUpState {
    private String signUpError = "";

    public String getSignUpError() {
        return signUpError;
    }

    public void setSignUpError(String signUpError) {
        this.signUpError = signUpError == null ? "" : signUpError;
    }
}
