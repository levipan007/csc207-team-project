package data_access;

import entity.Order;
import entity.OrderItem;
import entity.OrderStatus;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import use_case.shared.DataAccessException;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class JsonOrderDataAccessObjectTest {
    private static final Instant PLACED_AT = Instant.parse("2026-12-06T17:00:00Z");
    private static final Instant DAY_START = Instant.parse("2026-12-06T05:00:00Z");
    private static final Instant DAY_END = DAY_START.plus(Duration.ofDays(1));

    @TempDir
    Path directory;

    @Test
    void firstOrderNumberIsOneAndNumbersCountUpPerTruck() {
        final JsonOrderDataAccessObject dao = new JsonOrderDataAccessObject(directory);
        assertEquals(1, dao.nextOrderNumber("truck-a", DAY_START, DAY_END));

        dao.save(order("a1", "truck-a", 1));
        dao.save(order("a7", "truck-a", 7));
        dao.save(order("b1", "truck-b", 1));

        assertEquals(8, dao.nextOrderNumber("truck-a", DAY_START, DAY_END));
        assertEquals(2, dao.nextOrderNumber("truck-b", DAY_START, DAY_END));
        assertEquals(1, dao.nextOrderNumber("truck-c", DAY_START, DAY_END));
    }

    @Test
    void numbersKeepCountingAfterOrdersAreFinishedOrCancelled() {
        final JsonOrderDataAccessObject dao = new JsonOrderDataAccessObject(directory);
        final Order finished = order("a1", "truck-a", 1);
        finished.startCooking();
        finished.markReady(PLACED_AT.plusSeconds(60));
        finished.complete(PLACED_AT.plusSeconds(120));
        dao.save(finished);
        final Order cancelled = order("a2", "truck-a", 2);
        cancelled.cancel();
        dao.save(cancelled);

        assertEquals(3, dao.nextOrderNumber("truck-a", DAY_START, DAY_END));
    }

    @Test
    void numbersOnlyCountOrdersPlacedThatDay() {
        final JsonOrderDataAccessObject dao = new JsonOrderDataAccessObject(directory);
        dao.save(new Order("y1", "truck-a", 41, List.of(new OrderItem("burger", "Burger", 1250, 1, "")),
                DAY_START.minusSeconds(1)));
        assertEquals(1, dao.nextOrderNumber("truck-a", DAY_START, DAY_END));

        dao.save(new Order("t1", "truck-a", 1, List.of(new OrderItem("burger", "Burger", 1250, 1, "")),
                DAY_START));
        assertEquals(2, dao.nextOrderNumber("truck-a", DAY_START, DAY_END));
        assertEquals(42, dao.nextOrderNumber("truck-a", DAY_START.minus(Duration.ofDays(1)), DAY_START));
    }

    @Test
    void savedOrderReloadsWithItemsStatusAndTimes() {
        final Order order = new Order("a1", "truck-a", 4, List.of(
                new OrderItem("burger", "Burger", 1250, 2, "No onions"),
                new OrderItem("pop", "Pop", 250, 1, "")), PLACED_AT);
        order.startCooking();
        order.markReady(PLACED_AT.plusSeconds(300));
        new JsonOrderDataAccessObject(directory).save(order);

        final Order reloaded = new JsonOrderDataAccessObject(directory).findOrder("truck-a", "a1").orElseThrow();

        assertEquals(4, reloaded.getOrderNumber());
        assertEquals(OrderStatus.READY, reloaded.getStatus());
        assertEquals(PLACED_AT, reloaded.getCreatedAt());
        assertEquals(PLACED_AT.plusSeconds(300), reloaded.getReadyAt());
        assertNull(reloaded.getCompletedAt());
        assertEquals(2, reloaded.getItems().size());
        assertEquals("No onions", reloaded.getItems().get(0).getNote());
        assertEquals(2750, reloaded.totalCents());
    }

    @Test
    void savingAgainReplacesTheOrderInsteadOfAddingOne() {
        final JsonOrderDataAccessObject dao = new JsonOrderDataAccessObject(directory);
        final Order order = order("a1", "truck-a", 1);
        dao.save(order);
        order.addItem(new OrderItem("fries", "Fries", 500, 1, ""));
        order.startCooking();
        dao.save(order);

        final Order reloaded = dao.findOrder("truck-a", "a1").orElseThrow();
        assertEquals(OrderStatus.IN_PROGRESS, reloaded.getStatus());
        assertEquals(2, reloaded.getItems().size());
        assertEquals(1, dao.findOpenOrders("truck-a").size());
    }

    @Test
    void anotherTrucksOrderIsNotFoundAndCannotBeTakenOver() throws IOException {
        final JsonOrderDataAccessObject dao = new JsonOrderDataAccessObject(directory);
        dao.save(order("a1", "truck-a", 1));
        final String before = Files.readString(directory.resolve("orders.json"));

        assertTrue(dao.findOrder("truck-b", "a1").isEmpty());
        assertTrue(dao.findOrder("truck-a", "missing").isEmpty());
        assertThrows(DataAccessException.class, () -> dao.save(order("a1", "truck-b", 1)));
        assertEquals(before, Files.readString(directory.resolve("orders.json")));
    }

    @Test
    void openOrdersLeaveOutFinishedAndCancelledOnesAndAreSortedByNumber() {
        final JsonOrderDataAccessObject dao = new JsonOrderDataAccessObject(directory);
        dao.save(order("a3", "truck-a", 3));
        final Order inProgress = order("a1", "truck-a", 1);
        inProgress.startCooking();
        dao.save(inProgress);
        final Order cancelled = order("a2", "truck-a", 2);
        cancelled.cancel();
        dao.save(cancelled);
        dao.save(order("b1", "truck-b", 1));

        final List<Order> open = dao.findOpenOrders("truck-a");

        assertEquals(2, open.size());
        assertEquals(1, open.get(0).getOrderNumber());
        assertEquals(3, open.get(1).getOrderNumber());
    }

    @Test
    void missingFileMeansNoOrders() {
        final JsonOrderDataAccessObject dao = new JsonOrderDataAccessObject(directory);
        assertTrue(dao.findOpenOrders("truck-a").isEmpty());
        assertTrue(Files.notExists(directory.resolve("orders.json")));
    }

    @Test
    void malformedFileIsReportedAndLeftAlone() throws IOException {
        final Path file = directory.resolve("orders.json");
        Files.writeString(file, "{\"schemaVersion\": 1, \"orders\": [{\"id\": \"a1\"}]}");
        final JsonOrderDataAccessObject dao = new JsonOrderDataAccessObject(directory);

        assertThrows(DataAccessException.class, () -> dao.findOpenOrders("truck-a"));
        assertThrows(DataAccessException.class, () -> dao.save(order("a2", "truck-a", 2)));
        assertEquals("{\"schemaVersion\": 1, \"orders\": [{\"id\": \"a1\"}]}", Files.readString(file));
    }

    private static Order order(String id, String truckId, int number) {
        return new Order(id, truckId, number, List.of(new OrderItem("burger", "Burger", 1250, 1, "")), PLACED_AT);
    }
}
