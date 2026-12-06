package interface_adapter.accounts.logged_in;

/** Who is logged in, shown on the Settings tab. */
public class LoggedInState {
    /** Which part of the Settings tab should show the saved values again. */
    public static final String ALL = "all";
    public static final String PROFILE = "profile";
    public static final String TRUCK = "truck";

    private String username = "";
    private String displayName = "";
    private String truckName = "";
    private String email = "";
    private String cuisine = "";
    private String message = "";
    private boolean error;
    private String changedPart = ALL;

    public String getUsername() {
        return username;
    }

    public void setUsername(String username) {
        this.username = username == null ? "" : username;
    }

    public String getDisplayName() {
        return displayName;
    }

    public void setDisplayName(String displayName) {
        this.displayName = displayName == null ? "" : displayName;
    }

    public String getTruckName() {
        return truckName;
    }

    public void setTruckName(String truckName) {
        this.truckName = truckName == null ? "" : truckName;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email == null ? "" : email;
    }

    public String getCuisine() {
        return cuisine;
    }

    public void setCuisine(String cuisine) {
        this.cuisine = cuisine == null ? "" : cuisine;
    }

    public String getMessage() {
        return message;
    }

    public boolean isError() {
        return error;
    }

    /** A normal message, e.g. "Profile saved." */
    public void setMessage(String message) {
        this.message = message == null ? "" : message;
        this.error = false;
    }

    public void setError(String errorMessage) {
        this.message = errorMessage == null ? "" : errorMessage;
        this.error = true;
    }

    public String getChangedPart() {
        return changedPart;
    }

    /**
     * ALL after logging in, PROFILE after saving the profile, TRUCK after saving the
     * truck. The Settings tab only refreshes that part, so unsaved typing in the
     * other form is kept.
     */
    public void setChangedPart(String changedPart) {
        this.changedPart = changedPart == null ? ALL : changedPart;
    }
}
