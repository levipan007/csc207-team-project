package use_case.ordering.edit_order;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import use_case.ordering.order.OrderLineRequest;

/** The order to edit and every line it should have afterwards. */
public final class EditOrderInputData {
    private final String truckId;
    private final String orderId;
    private final List<OrderLineRequest> lines;

    public EditOrderInputData(String truckId, String orderId, List<OrderLineRequest> lines) {
        this.truckId = truckId;
        this.orderId = orderId;
        this.lines = lines == null ? null : Collections.unmodifiableList(new ArrayList<>(lines));
    }

    public String getTruckId() { return truckId; }
    public String getOrderId() { return orderId; }

    /** The new lines, or null if none were given. */
    public List<OrderLineRequest> getLines() { return lines; }
}
