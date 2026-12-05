package use_case.menu_management.add_menu_item;

import entity.MenuItem;

/** Storage operations needed by this use case. */
public interface AddMenuItemDataAccessInterface {
    /** Inserts once per ID. On retry, returns this truck's stored item without changing it. */
    MenuItem createIfAbsent(MenuItem item);
}
