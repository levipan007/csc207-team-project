package interface_adapter.menu_management.add_menu_item;

import interface_adapter.menu_management.menu.MenuPresenterSupport;
import interface_adapter.menu_management.menu.MenuViewModel;
import use_case.menu_management.add_menu_item.AddMenuItemOutputBoundary;
import use_case.menu_management.add_menu_item.AddMenuItemOutputData;

/** Updates the shared menu display after this action completes. */
public final class AddMenuItemPresenter extends MenuPresenterSupport implements AddMenuItemOutputBoundary {
    public AddMenuItemPresenter(MenuViewModel viewModel) { super(viewModel); }
    @Override
    public void prepareSuccessView(AddMenuItemOutputData output) {
        String message = "Menu item saved.";
        if (output.getItem().isArchived()) {
            message = "This item was already saved and archived. Choose New item to add another.";
        } else if (!output.matchesForm()) {
            message = "This item was already saved with different details. Use Edit selected to change it.";
        }
        presentItem(output.getItem(), message, output.matchesForm());
    }
}
