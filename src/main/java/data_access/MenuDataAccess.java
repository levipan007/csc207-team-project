package data_access;

import use_case.menu_management.add_menu_item.AddMenuItemDataAccessInterface;
import use_case.menu_management.archive_menu_item.ArchiveMenuItemDataAccessInterface;
import use_case.menu_management.change_availability.ChangeAvailabilityDataAccessInterface;
import use_case.menu_management.edit_menu_item.EditMenuItemDataAccessInterface;
import use_case.menu_management.view_menu.ViewMenuDataAccessInterface;
import use_case.ordering.edit_order.EditOrderMenuDataAccessInterface;
import use_case.ordering.place_order.PlaceOrderMenuDataAccessInterface;
import use_case.ordering.view_order_menu.ViewOrderMenuDataAccessInterface;

/**
 * Every menu use case's storage needs, so the app can swap JSON for Supabase in one place.
 * Ordering reads the menu through it too.
 */
public interface MenuDataAccess extends AddMenuItemDataAccessInterface, EditMenuItemDataAccessInterface,
        ArchiveMenuItemDataAccessInterface, ChangeAvailabilityDataAccessInterface, ViewMenuDataAccessInterface,
        PlaceOrderMenuDataAccessInterface, EditOrderMenuDataAccessInterface, ViewOrderMenuDataAccessInterface {
}
