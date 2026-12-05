package interface_adapter.accounts.logged_in;

/** Who is logged in, shown on the Settings tab. */
public class LoggedInState {
    private String username = "";
    private String displayName = "";
    private String truckName = "";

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
}
