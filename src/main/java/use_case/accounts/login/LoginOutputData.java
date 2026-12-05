package use_case.accounts.login;

/** Who logged in and which truck they run. */
public class LoginOutputData {
    private final String ownerId;
    private final String truckId;
    private final String username;
    private final String displayName;
    private final String truckName;

    public LoginOutputData(String ownerId, String truckId, String username, String displayName,
                           String truckName) {
        this.ownerId = ownerId;
        this.truckId = truckId;
        this.username = username;
        this.displayName = displayName;
        this.truckName = truckName;
    }

    public String getOwnerId() {
        return ownerId;
    }

    public String getTruckId() {
        return truckId;
    }

    public String getUsername() {
        return username;
    }

    public String getDisplayName() {
        return displayName;
    }

    public String getTruckName() {
        return truckName;
    }
}
