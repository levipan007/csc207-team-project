package use_case.accounts.login;

/** Who logged in and which truck they run. */
public class LoginOutputData {
    private final String ownerId;
    private final String truckId;
    private final String username;
    private final String displayName;
    private final String truckName;
    private final String email;
    private final String cuisine;

    public LoginOutputData(String ownerId, String truckId, String username, String displayName,
                           String truckName) {
        this(ownerId, truckId, username, displayName, truckName, "", "");
    }

    public LoginOutputData(String ownerId, String truckId, String username, String displayName,
                           String truckName, String email, String cuisine) {
        this.ownerId = ownerId;
        this.truckId = truckId;
        this.username = username;
        this.displayName = displayName;
        this.truckName = truckName;
        this.email = email;
        this.cuisine = cuisine;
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

    public String getEmail() {
        return email;
    }

    public String getCuisine() {
        return cuisine;
    }
}
