package use_case.ordering.place_order;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import use_case.ordering.order.OrderLineRequest;

/** The truck placing the order and the lines in the cart. */
public final class PlaceOrderInputData {
    private final String truckId;
    private final List<OrderLineRequest> lines;

    public PlaceOrderInputData(String truckId, List<OrderLineRequest> lines) {
        this.truckId = truckId;
        this.lines = lines == null ? null : Collections.unmodifiableList(new ArrayList<>(lines));
    }

    public String getTruckId() { return truckId; }

    /** The requested lines, or null if none were given. */
    public List<OrderLineRequest> getLines() { return lines; }
}
