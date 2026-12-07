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
        // Each helper does one job and returns its result, e.g. units = {taco=5}, revenue = {taco=2500}.
        Map<String, Integer> units = unitsPerItem(sales);
        Map<String, Long> revenue = revenuePerItem(sales);
        Map<String, Integer> previousUnits = unitsPerItem(previousSales);
        Map<String, String> names = newestNames(sales, previousSales);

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

    /** Units sold per item ID across these sales. addExact makes a total too large throw instead of wrapping. */
    private static Map<String, Integer> unitsPerItem(List<CompletedSale> sales) {
        Map<String, Integer> units = new HashMap<>();
        for (CompletedSale sale : sales) {
            for (SaleLine line : sale.getLines()) {
                units.merge(line.getItemId(), line.getQuantity(), Math::addExact);
            }
        }
        return units;
    }

    /** Revenue in cents per item ID across these sales. */
    private static Map<String, Long> revenuePerItem(List<CompletedSale> sales) {
        Map<String, Long> revenue = new HashMap<>();
        for (CompletedSale sale : sales) {
            for (SaleLine line : sale.getLines()) {
                revenue.merge(line.getItemId(), line.getLineTotalCents(), Math::addExact);
            }
        }
        return revenue;
    }

    /** Each item's name from its most recent sale in either period (an item may have been renamed). */
    private static Map<String, String> newestNames(List<CompletedSale> sales, List<CompletedSale> previousSales) {
        List<CompletedSale> allSales = new ArrayList<>(previousSales);
        allSales.addAll(sales);
        Map<String, String> names = new HashMap<>();
        Map<String, Instant> nameTimes = new HashMap<>();
        for (CompletedSale sale : allSales) {
            Instant completedAt = sale.getCompletedAt();
            for (SaleLine line : sale.getLines()) {
                Instant nameTime = nameTimes.get(line.getItemId());
                if (nameTime == null || !completedAt.isBefore(nameTime)) {
                    names.put(line.getItemId(), line.getNameAtPurchase());
                    nameTimes.put(line.getItemId(), completedAt);
                }
            }
        }
        return names;
    }
}
