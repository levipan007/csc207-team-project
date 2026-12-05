package use_case.accounts.edit_profile;

import entity.Owner;

/** What the edit profile use case needs from storage. */
public interface EditProfileDataAccessInterface {
    /** Returns the owner with this ID, or null if there is none. */
    Owner getOwner(String ownerId);

    /** Replaces the saved owner that has the same ID. */
    void saveOwner(Owner owner);
}
