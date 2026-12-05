package use_case.accounts.edit_profile;

/** The saved name and email. */
public class EditProfileOutputData {
    private final String displayName;
    private final String email;

    public EditProfileOutputData(String displayName, String email) {
        this.displayName = displayName;
        this.email = email;
    }

    public String getDisplayName() {
        return displayName;
    }

    public String getEmail() {
        return email;
    }
}
