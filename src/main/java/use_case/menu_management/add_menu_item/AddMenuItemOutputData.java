package use_case.menu_management.add_menu_item;

import java.util.Objects;
import use_case.menu_management.menu.MenuItemData;

/** The item successfully saved by this action. */
public final class AddMenuItemOutputData {
    private final MenuItemData item;
    private final boolean matchesForm;

    public AddMenuItemOutputData(MenuItemData item) {
        this(item, true);
    }

    public AddMenuItemOutputData(MenuItemData item, boolean matchesForm) {
        this.item = Objects.requireNonNull(item, "item");
        this.matchesForm = matchesForm;
    }

    public MenuItemData getItem() { return item; }
    public boolean matchesForm() { return matchesForm; }
}
