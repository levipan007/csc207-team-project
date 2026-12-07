package data_access;

import use_case.ordering.cancel_order.CancelOrderDataAccessInterface;
import use_case.ordering.edit_order.EditOrderDataAccessInterface;
import use_case.ordering.place_order.PlaceOrderDataAccessInterface;

/** Every order storage operation the ordering use cases need. Implemented with JSON. */
public interface OrderDataAccess extends PlaceOrderDataAccessInterface, EditOrderDataAccessInterface,
        CancelOrderDataAccessInterface {
}
