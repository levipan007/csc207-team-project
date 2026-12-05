package use_case.accounts.edit_profile;

/** The logged-in owner and the new name and email they typed. */
public class EditProfileInputData {
    private final String ownerId;
    private final String displayName;
    private final String email;

    public EditProfileInputData(String ownerId, String displayName, String email) {
        this.ownerId = ownerId;
        this.displayName = displayName;
        this.email = email;
    }

    public String getOwnerId() {
        return ownerId;
    }

    public String getDisplayName() {
        return displayName;
    }

    public String getEmail() {
        return email;
    }
}
