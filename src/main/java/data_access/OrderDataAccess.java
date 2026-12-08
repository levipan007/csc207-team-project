package data_access;

import use_case.analysis.order_priority.OrderPriorityDataAccessInterface;
import use_case.ordering.cancel_order.CancelOrderDataAccessInterface;
import use_case.ordering.edit_order.EditOrderDataAccessInterface;
import use_case.ordering.finish_order.FinishOrderDataAccessInterface;
import use_case.ordering.mark_ready.MarkReadyDataAccessInterface;
import use_case.ordering.place_order.PlaceOrderDataAccessInterface;
import use_case.ordering.start_cooking.StartCookingDataAccessInterface;
import use_case.ordering.view_open_orders.ViewOpenOrdersDataAccessInterface;

/**
 * Every order storage operation the ordering use cases need. Implemented with JSON.
 * Order priority (Heng) reads the open orders through it as well.
 */
public interface OrderDataAccess extends PlaceOrderDataAccessInterface, EditOrderDataAccessInterface,
        CancelOrderDataAccessInterface, StartCookingDataAccessInterface, MarkReadyDataAccessInterface,
        FinishOrderDataAccessInterface, ViewOpenOrdersDataAccessInterface, OrderPriorityDataAccessInterface {
}
