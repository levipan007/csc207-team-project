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
 
/** An item in an analysis ranking. */
public final class RankItemInteractor implements RankItemInputBoundary {
    private final RankItemDataAccessInterface dataAccess;
    private final RankItemOutputBoundary presenter;

    public RankItemInteractor(RankItemDataAccessInterface dataAccess, RankItemOutputBoundary presenter) {
        this.dataAccess = dataAccess;
        this.presenter = presenter;
    }

    @Override
    public void execute(RankItemInputData inputData) {
        String timePeriod = inputData.getTimePeriod();
        SortRanking sorting = inputData.getSorting();
        Period period;
        try {
            period = Period.parse(timePeriod);
        }
        catch (DateTimeParseException exception) {
            // The current UI never reaches this: the dropdown only sends valid period codes.
            // It is here in case the way the input is chosen changes later (another view,
            // a typed-in period, a different controller), so a bad period fails cleanly.
            presenter.prepareFailView("Choose a valid time period.");
            return;
        }



        LocalDateTime now = LocalDateTime.now();
        LocalDateTime startDate = now.minus(period);
        // The period of the same length just before this one, for the trending sort.
        LocalDateTime previousStartDate = startDate.minus(period);
        List<CompletedSale> sales;
        List<CompletedSale> previousSales;


        try {
            sales = dataAccess.getSalesData(inputData.getTruckId(), startDate, now);
            previousSales = dataAccess.getSalesData(inputData.getTruckId(),
                    previousStartDate, startDate); //PreviousStartDate is for the trend sorting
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
            // The other sorts only look at this period: nothing sold means an empty ranking.
            // That is a valid result, not a failure, so the screen clears its old rows.
            // (Returning here also stops items sold only last period from showing with 0 units.)
            presenter.prepareSuccessView(new RankItemOutputData(Collections.emptyList()));
            return;
        }

        // Add up every sale line, per item ID, separately for each period.
        Map<String, Integer> units = new HashMap<>();
        Map<String, Long> revenue = new HashMap<>();
        Map<String, Integer> previousUnits = new HashMap<>();
        Map<String, Long> previousRevenue = new HashMap<>();
        Map<String, String> names = new HashMap<>();
        Map<String, Instant> nameTimes = new HashMap<>();
        addUp(sales, units, revenue, names, nameTimes);
        addUp(previousSales, previousUnits, previousRevenue, names, nameTimes);

        // One total per item sold this period. Only trending also includes items that sold
        // just last period (with 0 units now), so it can show them dropping. The other sorts
        // rank this period alone, so last period's items must not appear with 0 sold.
        Set<String> itemIds = new HashSet<>(units.keySet());
        if (sorting.usesPreviousPeriod()) {
            itemIds.addAll(previousUnits.keySet());
        }
        List<ItemSalesTotal> itemTotals = new ArrayList<>();

        for (String itemId : itemIds) {
            itemTotals.add(new ItemSalesTotal(itemId, names.get(itemId),
                    units.getOrDefault(itemId, 0),
                    revenue.getOrDefault(itemId, 0L),
                    previousUnits.getOrDefault(itemId, 0)));
        }

        // Sort with whichever strategy the user picked. sort() reorders this same list.
        itemTotals.sort(sorting);

        // Wrap the ranking in output data and hand it to the presenter.
        presenter.prepareSuccessView(new RankItemOutputData(itemTotals));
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
