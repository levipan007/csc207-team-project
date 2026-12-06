package interface_adapter.menu_management.add_menu_item;

import interface_adapter.session.CurrentSession;
import use_case.menu_management.add_menu_item.AddMenuItemInputBoundary;
import use_case.menu_management.add_menu_item.AddMenuItemInputData;
import java.util.Objects;
import java.util.UUID;

/** Starts the AddMenuItem use case with the truck in the current session. */
public final class AddMenuItemController {
    private final AddMenuItemInputBoundary inputBoundary;
    private final CurrentSession session;
    private String draftItemId;
    private String draftTruckId;

    public AddMenuItemController(AddMenuItemInputBoundary inputBoundary, CurrentSession session) {
        this.inputBoundary = Objects.requireNonNull(inputBoundary);
        this.session = Objects.requireNonNull(session);
    }

    public void execute(String name, String description, String price, String imageReference) {
        execute(name, description, price, imageReference, "", "");
    }

    public void execute(String name, String description, String price, String imageReference,
                        String category, String prepTime) {
        final String truckId = session.getTruckId();
        if (draftItemId == null || !truckId.equals(draftTruckId)) {
            draftItemId = UUID.randomUUID().toString();
            draftTruckId = truckId;
        }
        inputBoundary.execute(new AddMenuItemInputData(truckId, draftItemId, name, description,
                price, imageReference, category, prepTime));
    }

    /** The form was cleared after a confirmed save, or the owner chose to start over. */
    public void clearDraft() {
        draftItemId = null;
        draftTruckId = null;
    }
}
