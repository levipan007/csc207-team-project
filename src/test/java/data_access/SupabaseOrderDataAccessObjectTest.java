package data_access;

import entity.Order;
import entity.OrderItem;
import entity.OrderStatus;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.Test;
import use_case.shared.DataAccessException;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SupabaseOrderDataAccessObjectTest {
    private static final Instant PLACED = Instant.parse("2026-12-07T17:00:00Z");
    private static final Instant DAY_START = Instant.parse("2026-12-07T05:00:00Z");
    private static final Instant DAY_END = Instant.parse("2026-12-08T05:00:00Z");

    @Test
    void theNextNumberIsOneMoreThanTheDaysHighest() {
        final FakeTransport transport = new FakeTransport().reply(200, "[{\"number\":7}]").reply(200, "[]");
        final SupabaseOrderDataAccessObject dao = new SupabaseOrderDataAccessObject(FakeTransport.client(transport));

        assertEquals(8, dao.nextOrderNumber("truck-1", DAY_START, DAY_END));
        assertEquals(1, dao.nextOrderNumber("truck-1", DAY_START, DAY_END), "the first order of the day is #1");
        final String query = URLDecoder.decode(transport.requests.get(0).uri().getRawQuery(), StandardCharsets.UTF_8);
        assertTrue(query.contains("truck_id=eq.truck-1"), query);
        assertTrue(query.contains("placed_at=gte.2026-12-07T05:00:00Z&placed_at=lt.2026-12-08T05:00:00Z"), query);
        assertTrue(query.contains("order=number.desc&limit=1"), query);
    }

    @Test
    void savingWritesTheOrderEachLineAndRemovesLinesAnEditTookAway() {
        final FakeTransport transport = new FakeTransport().reply(200, "[]")
                .reply(201, "").reply(201, "").reply(201, "").reply(204, "");
        final Order order = new Order("o1", "truck-1", 3, List.of(
                new OrderItem("burger", "Burger", 1250, 2, "No onions"),
                new OrderItem("pop", "Pop", 250, 1, "")), PLACED);

        new SupabaseOrderDataAccessObject(FakeTransport.client(transport)).save(order);

        assertEquals(5, transport.requests.size());
        assertTrue(transport.requests.get(1).uri().getPath().endsWith("/orders"));
        final String orderRow = transport.bodies.get(1);
        assertTrue(orderRow.contains("\"status\":\"PLACED\"") && orderRow.contains("\"number\":3"), orderRow);
        assertTrue(orderRow.contains("\"ready_at\":null"), orderRow);
        assertTrue(transport.requests.get(2).uri().getPath().endsWith("/order_items"));
        assertTrue(transport.bodies.get(2).contains("\"line_no\":1") && transport.bodies.get(2).contains("No onions"));
        assertTrue(transport.bodies.get(3).contains("\"line_no\":2"));
        assertEquals("DELETE", transport.requests.get(4).method());
        assertEquals("order_id=eq.o1&line_no=gt.2", transport.requests.get(4).uri().getQuery());
    }

    @Test
    void anOrderIdCannotMoveToAnotherTruck() {
        final FakeTransport transport = new FakeTransport().reply(200, "[{\"truck_id\":\"truck-2\"}]");
        final Order order = new Order("o1", "truck-1", 1, List.of(new OrderItem("pop", "Pop", 250, 1, "")), PLACED);
        assertThrows(DataAccessException.class,
                () -> new SupabaseOrderDataAccessObject(FakeTransport.client(transport)).save(order));
        assertEquals(1, transport.requests.size(), "nothing is written");
    }

    @Test
    void openOrdersComeBackWithTheirLinesInOrderAndTimes() {
        final FakeTransport transport = new FakeTransport().reply(200, "[{\"id\":\"o1\",\"truck_id\":\"truck-1\","
                + "\"number\":4,\"status\":\"READY\",\"placed_at\":\"2026-12-07T17:00:00+00:00\","
                + "\"ready_at\":\"2026-12-07T17:09:30.5+00:00\",\"completed_at\":null,\"order_items\":["
                + "{\"line_no\":2,\"item_id\":\"pop\",\"name_at_order\":\"Pop\",\"unit_price_cents\":250,"
                + "\"quantity\":1,\"note\":\"\"},"
                + "{\"line_no\":1,\"item_id\":\"burger\",\"name_at_order\":\"Burger\",\"unit_price_cents\":1250,"
                + "\"quantity\":2,\"note\":\"No onions\"}]}]");
        final List<Order> open = new SupabaseOrderDataAccessObject(FakeTransport.client(transport))
                .findOpenOrders("truck-1");

        final Order order = open.get(0);
        assertEquals(OrderStatus.READY, order.getStatus());
        assertEquals(PLACED, order.getCreatedAt());
        assertEquals(Instant.parse("2026-12-07T17:09:30.5Z"), order.getReadyAt());
        assertNull(order.getCompletedAt());
        assertEquals("Burger", order.getItems().get(0).getNameAtOrder());
        assertEquals("No onions", order.getItems().get(0).getNote());
        assertEquals(2750, order.totalCents());
        final String query = URLDecoder.decode(transport.requests.get(0).uri().getRawQuery(), StandardCharsets.UTF_8);
        assertTrue(query.contains("status=in.(PLACED,IN_PROGRESS,READY)"), query);
    }

    @Test
    void findingAnOrderChecksTheTruckAndMissingOnesAreEmpty() {
        final FakeTransport transport = new FakeTransport().reply(200, "[]");
        assertTrue(new SupabaseOrderDataAccessObject(FakeTransport.client(transport))
                .findOrder("truck-1", "o1").isEmpty());
        final String query = transport.requests.get(0).uri().getQuery();
        assertTrue(query.contains("id=eq.o1&truck_id=eq.truck-1"), query);
    }

    @Test
    void malformedOrdersBecomeDataAccessExceptions() {
        final FakeTransport transport = new FakeTransport()
                .reply(200, "[{\"id\":\"o1\",\"truck_id\":\"truck-1\",\"number\":1,\"status\":\"LOST\","
                        + "\"placed_at\":\"2026-12-07T17:00:00+00:00\",\"order_items\":[]}]");
        assertThrows(DataAccessException.class, () -> new SupabaseOrderDataAccessObject(
                FakeTransport.client(transport)).findOpenOrders("truck-1"));
    }
}
