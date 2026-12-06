package use_case.menu_management.add_menu_item;

import entity.MenuItem;
import java.util.Objects;
import use_case.shared.DataAccessException;
import use_case.menu_management.menu.MenuItemData;
import use_case.menu_management.menu.MenuValidation;

/** Creates and stores one menu item after validating the owner's request. */
public final class AddMenuItemInteractor implements AddMenuItemInputBoundary {
    private final AddMenuItemDataAccessInterface dataAccess;
    private final AddMenuItemOutputBoundary presenter;

    public AddMenuItemInteractor(AddMenuItemDataAccessInterface dataAccess,
                                 AddMenuItemOutputBoundary presenter) {
        this.dataAccess = Objects.requireNonNull(dataAccess, "dataAccess");
        this.presenter = Objects.requireNonNull(presenter, "presenter");
    }

    @Override
    public void execute(AddMenuItemInputData inputData) {
        if (inputData == null) {
            presenter.prepareFailView("Menu item details are required.");
            return;
        }
        final MenuItem item;
        try {
            long cents = MenuValidation.parsePriceCents(inputData.getPrice());
            int prepTime = MenuValidation.parsePrepTimeMinutes(inputData.getPrepTime());
            item = new MenuItem(inputData.getItemId(), inputData.getTruckId(), inputData.getName(),
                    inputData.getDescription(), cents, inputData.getImageReference(), true, false,
                    inputData.getCategory(), prepTime);
        }
        catch (IllegalArgumentException exception) {
            presenter.prepareFailView(exception.getMessage());
            return;
        }
        final MenuItem saved;
        try {
            saved = dataAccess.createIfAbsent(item);
        }
        catch (DataAccessException exception) {
            presenter.prepareFailView("Could not confirm the save. Try Add item again with the same details.");
            return;
        }
        final boolean matchesForm = saved.getName().equals(item.getName())
                && saved.getPriceCents() == item.getPriceCents()
                && saved.getDescription().equals(item.getDescription())
                && saved.getImageReference().equals(item.getImageReference())
                && saved.getCategory().equals(item.getCategory())
                && saved.getPrepTimeMinutes() == item.getPrepTimeMinutes();
        presenter.prepareSuccessView(new AddMenuItemOutputData(new MenuItemData(saved), matchesForm));
    }
}
