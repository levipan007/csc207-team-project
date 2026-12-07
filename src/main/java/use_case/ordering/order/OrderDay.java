package use_case.ordering.order;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;

/**
 * The business day order numbers count within: today in the clock's time zone,
 * from midnight to the next midnight. Order numbers start again at 1 each day.
 */
public final class OrderDay {
    private OrderDay() {
    }

    /** The first instant of today. */
    public static Instant start(Clock clock) {
        return LocalDate.now(clock).atStartOfDay(clock.getZone()).toInstant();
    }

    /** The first instant of tomorrow. */
    public static Instant end(Clock clock) {
        return LocalDate.now(clock).plusDays(1).atStartOfDay(clock.getZone()).toInstant();
    }
}
