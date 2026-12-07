package use_case.analysis.rank_item;

import entity.CompletedSale;
import entity.SaleLine;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.Period;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import use_case.shared.DataAccessException;

/** Ranks a truck's menu items by their sales over a period, sorted the way the owner chose. */
public final class RankItemInteractor implements RankItemInputBoundary {
    private final RankItemDataAccessInterface dataAccess;
    private final RankItemOutputBoundary presenter;

    public RankItemInteractor(RankItemDataAccessInterface dataAccess, RankItemOutputBoundary presenter) {
        this.dataAccess = dataAccess;
        this.presenter = presenter;
    }

    @Override
    public void execute(RankItemInputData inputData) {
        String truckId = inputData.getTruckId();
        SortRanking sorting = inputData.getSorting();
        Period period = parsePeriod(inputData.getTimePeriod());
        // The current UI always sends a logged-in truck, a period from the dropdown and a sort
        // from the factory. These checks make any other bad request fail cleanly instead of crashing.
        if (truckId == null || truckId.trim().isEmpty()) {
            presenter.prepareFailView("Log in to a truck to rank its items.");
            return;
        }
        if (period == null) {
            presenter.prepareFailView("Choose a valid time period.");
            return;
        }
        if (sorting == null) {
            presenter.prepareFailView("Choose how to sort the items.");
            return;
        }

        // This period runs from (now - period) up to now. Trending also needs the period of the
        // same length just before it; the other sorts only look at this period.
        LocalDateTime now = LocalDateTime.now();
        LocalDateTime startDate = now.minus(period);
        List<CompletedSale> sales;
        List<CompletedSale> previousSales = Collections.emptyList();
        try {
            sales = dataAccess.getSalesData(truckId, startDate, now);
            if (sorting.usesPreviousPeriod()) {
                previousSales = dataAccess.getSalesData(truckId, startDate.minus(period), startDate);
            }
        }
        catch (DataAccessException exception) {
            // The sales could not be loaded (file unreadable, Supabase unreachable, ...).
            presenter.prepareFailView(exception.getMessage());
            return;
        }

        if (sorting.usesPreviousPeriod()) {
            // Trending compares with the period before, so it needs sales from then. Without them
            // the ranking is empty (a valid result, not a failure), so the screen clears its old rows.
            if (previousSales.isEmpty()) {
                presenter.prepareSuccessView(new RankItemOutputData(Collections.emptyList(), true));
                return;
            }
        }
        else if (sales.isEmpty()) {
            // Nothing sold this period means an empty ranking: a valid result, not a failure,
            // so the screen clears its old rows.
            presenter.prepareSuccessView(new RankItemOutputData(Collections.emptyList()));
            return;
        }

        List<ItemSalesTotal> itemTotals;
        try {
            itemTotals = addUpPerItem(sales, previousSales);
        }
        catch (ArithmeticException exception) {
            // A total went past what a number can hold, so it can't be shown correctly.
            presenter.prepareFailView("The sales totals are too large to show.");
            return;
        }

        // Sort with whichever strategy the user picked. sort() reorders this same list.
        itemTotals.sort(sorting);
        presenter.prepareSuccessView(new RankItemOutputData(itemTotals));
    }

    /** The period, or null if it is missing or isn't a positive ISO-8601 period such as P7D. */
    private static Period parsePeriod(String text) {
        if (text == null) {
            return null;
        }
        try {
            Period period = Period.parse(text);
            if (period.isZero() || period.isNegative()) {
                return null;
            }
            return period;
        }
        catch (DateTimeParseException exception) {
            return null;
        }
    }

    /**
     * One total per item sold this period or (for trending) last period. An item that sold only
     * last period gets 0 units now, so trending can show it dropping. previousSales is empty for
     * the other sorts, so they only ever list items sold this period.
     */
    private static List<ItemSalesTotal> addUpPerItem(List<CompletedSale> sales, List<CompletedSale> previousSales) {
        Map<String, Integer> units = new HashMap<>();
        Map<String, Long> revenue = new HashMap<>();
        Map<String, Integer> previousUnits = new HashMap<>();
        Map<String, String> names = new HashMap<>();
        Map<String, Instant> nameTimes = new HashMap<>();
        addUp(sales, units, revenue, names, nameTimes);
        // Last period's revenue isn't shown, so it goes into a map that is thrown away.
        addUp(previousSales, previousUnits, new HashMap<>(), names, nameTimes);

        Set<String> itemIds = new HashSet<>(units.keySet());
        itemIds.addAll(previousUnits.keySet());
        // gives one ItemSalesTotal(itemId, name, unitsSold, revenueCents, previousUnitsSold) per item:
        //   ItemSalesTotal("taco",  "Taco",   5, 2500, 4)
        List<ItemSalesTotal> itemTotals = new ArrayList<>();
        for (String itemId : itemIds) {
            itemTotals.add(new ItemSalesTotal(itemId, names.get(itemId),
                    units.getOrDefault(itemId, 0),
                    revenue.getOrDefault(itemId, 0L),
                    previousUnits.getOrDefault(itemId, 0)));
        }
        return itemTotals;
    }

    /**
     * Adds every line of these sales into the per-item unit and revenue totals, and keeps
     * each item's name from its most recent sale (an item may have been renamed).
     */
    private static void addUp(List<CompletedSale> sales, Map<String, Integer> units, Map<String, Long> revenue,
                              Map<String, String> names, Map<String, Instant> nameTimes) {
        for (CompletedSale sale : sales) {
            Instant completedAt = sale.getCompletedAt();
            for (SaleLine line : sale.getLines()) {
                String itemId = line.getItemId();
                units.merge(itemId, line.getQuantity(), Math::addExact);
                revenue.merge(itemId, line.getLineTotalCents(), Math::addExact);
                Instant nameTime = nameTimes.get(itemId);
                if (nameTime == null || !completedAt.isBefore(nameTime)) {
                    names.put(itemId, line.getNameAtPurchase());
                    nameTimes.put(itemId, completedAt);
                }
            }
        }
    }
}
