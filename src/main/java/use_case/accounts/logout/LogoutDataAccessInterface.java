package use_case.accounts.logout;

/** What the logout use case needs from storage: to end a server-side login, if there is one. */
public interface LogoutDataAccessInterface {
    /** Ends the owner's session with the storage. Local storage has none, so the default does nothing. */
    default void endSession() {
    }
}
