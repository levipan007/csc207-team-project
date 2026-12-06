package interface_adapter.analysis.rank_item;

import data_access.CompletedSalesDataAccess;
import data_access.analysis.rank_item.RankItemDataAccessObject;
import entity.CompletedSale;
import entity.SaleLine;
import interface_adapter.session.CurrentSession;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.Test;
import use_case.analysis.rank_item.ItemSalesTotal;
import use_case.analysis.rank_item.RankItemInputData;
import use_case.analysis.rank_item.RankItemInteractor;
import use_case.analysis.rank_item.RankItemOutputData;
import use_case.analysis.rank_item.SortByLeastSold;
import use_case.analysis.rank_item.SortByRevenue;
import use_case.analysis.rank_item.SortByTrending;
import use_case.analysis.rank_item.SortByUnits;
import use_case.shared.DataAccessException;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Tests the Rank items controller, presenter, sort factory and view model. */
class RankItemAdaptersTest {

    // ---- Controller ----

    @Test
    void controllerSendsTheLoggedInTruckPeriodAndChosenSort() {
        AtomicReference<RankItemInputData> received = new AtomicReference<>();
        CurrentSession session = new CurrentSession();
        session.logIn("owner-A", "truck-A");
        RankItemController controller = new RankItemController(received::set, session);

        controller.execute("P7D", "revenue");

        assertEquals("truck-A", received.get().getTruckId());
        assertEquals("P7D", received.get().getTimePeriod());
        assertInstanceOf(SortByRevenue.class, received.get().getSorting());
    }

    @Test
    void controllerUsesTheTruckThatIsLoggedInWhenItRuns() {
        // The session can change after the controller is built, e.g. another truck logs in.
        AtomicReference<RankItemInputData> received = new AtomicReference<>();
        CurrentSession session = new CurrentSession();
        session.logIn("owner-A", "truck-A");
        RankItemController controller = new RankItemController(received::set, session);
        session.logIn("owner-B", "truck-B");

        controller.execute("P1M", "units");

        assertEquals("truck-B", received.get().getTruckId());
    }

    // ---- Sort factory ----

    @Test
    void factoryReturnsTheMatchingSortForEachKey() {
        assertInstanceOf(SortByUnits.class, SortRankingFactory.fromKey("units"));
        assertInstanceOf(SortByRevenue.class, SortRankingFactory.fromKey("revenue"));
        assertInstanceOf(SortByLeastSold.class, SortRankingFactory.fromKey("least"));
        assertInstanceOf(SortByTrending.class, SortRankingFactory.fromKey("trending"));
    }

    @Test
    void factoryRejectsUnknownOrMissingKeys() {
        assertThrows(IllegalArgumentException.class, () -> SortRankingFactory.fromKey("price"));
        assertThrows(IllegalArgumentException.class, () -> SortRankingFactory.fromKey(null));
    }

    // ---- Presenter ----

    @Test
    void successTurnsTotalsIntoRankedDisplayRowsAndNotifies() {
        RankItemViewModel model = new RankItemViewModel();
        AtomicInteger notifications = new AtomicInteger();
        model.addListener(notifications::incrementAndGet);
        RankItemPresenter presenter = new RankItemPresenter(model);

        presenter.prepareSuccessView(new RankItemOutputData(List.of(
                new ItemSalesTotal("taco", "Taco", 12, 2850, 0),
                new ItemSalesTotal("pop", "Pop", 3, 7, 0))));

        List<RankItemRow> rows = model.getState().getRows();
        assertEquals(2, rows.size());
        // Rank follows the order the interactor sent; numbers become screen text.
        assertEquals(1, rows.get(0).getRank());
        assertEquals("Taco", rows.get(0).getItemName());
        assertEquals("12", rows.get(0).getUnitsSold());
        assertEquals("$28.50", rows.get(0).getRevenue());
        assertEquals(2, rows.get(1).getRank());
        // Cents under ten still get two digits.
        assertEquals("$0.07", rows.get(1).getRevenue());
        assertEquals("", model.getState().getMessage());
        assertFalse(model.getState().isError());
        assertEquals(1, notifications.get());
    }

    @Test
    void successWithNoItemsShowsAnEmptyTableWithAMessage() {
        RankItemViewModel model = new RankItemViewModel();
        RankItemPresenter presenter = new RankItemPresenter(model);

        presenter.prepareSuccessView(new RankItemOutputData(Collections.emptyList()));

        assertTrue(model.getState().getRows().isEmpty());
        assertEquals("No sales in this period.", model.getState().getMessage());
        assertFalse(model.getState().isError());
    }

    @Test
    void missingPreviousPeriodClearsTheTableAndSaysWhy() {
        RankItemViewModel model = new RankItemViewModel();
        RankItemPresenter presenter = new RankItemPresenter(model);
        presenter.prepareSuccessView(new RankItemOutputData(List.of(
                new ItemSalesTotal("taco", "Taco", 12, 2850, 0))));

        presenter.prepareSuccessView(new RankItemOutputData(Collections.emptyList(), true));

        assertTrue(model.getState().getRows().isEmpty());
        assertEquals("There is no previous data to compare to.", model.getState().getMessage());
        assertFalse(model.getState().isError());
    }

    @Test
    void failureShowsTheErrorButKeepsTheLastRanking() {
        RankItemViewModel model = new RankItemViewModel();
        AtomicInteger notifications = new AtomicInteger();
        model.addListener(notifications::incrementAndGet);
        RankItemPresenter presenter = new RankItemPresenter(model);
        presenter.prepareSuccessView(new RankItemOutputData(List.of(
                new ItemSalesTotal("taco", "Taco", 12, 2850, 0))));

        presenter.prepareFailView("Sales could not be loaded.");

        assertTrue(model.getState().isError());
        assertEquals("Sales could not be loaded.", model.getState().getMessage());
        assertEquals(1, model.getState().getRows().size());
        assertEquals(2, notifications.get());
    }

    @Test
    void aLaterSuccessClearsTheEarlierError() {
        RankItemViewModel model = new RankItemViewModel();
        RankItemPresenter presenter = new RankItemPresenter(model);
        presenter.prepareFailView("Choose a valid time period.");

        presenter.prepareSuccessView(new RankItemOutputData(List.of(
                new ItemSalesTotal("taco", "Taco", 1, 500, 0))));

        assertFalse(model.getState().isError());
        assertEquals("", model.getState().getMessage());
    }

    // ---- Whole flow: controller -> interactor -> real DAO -> presenter -> view model ----

    @Test
    void switchingToAnEmptyPeriodClearsTheRowsAndSwitchingBackRestoresThem() {
        // One Burger sale two days ago: inside "Last 7 days", outside "Last day".
        CompletedSale burger = new CompletedSale("sale-1", "truck-A", Instant.now().minus(Duration.ofDays(2)),
                List.of(new SaleLine("burger", "Burger", 1200, 1)));
        RankItemViewModel model = new RankItemViewModel();
        RankItemController controller = wholeFlow(truckId -> List.of(burger), model);

        controller.execute("P7D", "units");
        assertEquals(1, model.getState().getRows().size());
        assertEquals("Burger", model.getState().getRows().get(0).getItemName());

        controller.execute("P1D", "units");
        // The Burger row from "Last 7 days" must not linger.
        assertTrue(model.getState().getRows().isEmpty());
        assertEquals("No sales in this period.", model.getState().getMessage());
        assertFalse(model.getState().isError());

        controller.execute("P7D", "units");
        assertEquals(1, model.getState().getRows().size());
        assertEquals("", model.getState().getMessage());
    }

    @Test
    void lastDayLeastSoldShowsOnlyThisPeriodsItems() {
        // Taco sold an hour ago (in "Last day"); fries sold 30 hours ago (the day before).
        CompletedSale taco = new CompletedSale("sale-1", "truck-A", Instant.now().minus(Duration.ofHours(1)),
                List.of(new SaleLine("taco", "Taco", 500, 2)));
        CompletedSale fries = new CompletedSale("sale-2", "truck-A", Instant.now().minus(Duration.ofHours(30)),
                List.of(new SaleLine("fries", "Fries", 400, 3)));
        RankItemViewModel model = new RankItemViewModel();
        RankItemController controller = wholeFlow(truckId -> List.of(taco, fries), model);

        controller.execute("P1D", "least");

        // Fries didn't sell in the last day, so they must not top Least sold with 0 units.
        assertEquals(1, model.getState().getRows().size());
        assertEquals("Taco", model.getState().getRows().get(0).getItemName());

        // Trending still compares with the day before, so fries show up there, dropping to 0.
        controller.execute("P1D", "trending");
        assertEquals(2, model.getState().getRows().size());
        assertEquals("Taco", model.getState().getRows().get(0).getItemName());
        assertEquals("Fries", model.getState().getRows().get(1).getItemName());
        assertEquals("0", model.getState().getRows().get(1).getUnitsSold());
    }

    @Test
    void switchingToTrendingWithNoPreviousSalesClearsTheRows() {
        // One Burger sale two days ago: "Last 7 days" ranks it, but the 7 days before that are empty.
        CompletedSale burger = new CompletedSale("sale-1", "truck-A", Instant.now().minus(Duration.ofDays(2)),
                List.of(new SaleLine("burger", "Burger", 1200, 1)));
        RankItemViewModel model = new RankItemViewModel();
        RankItemController controller = wholeFlow(truckId -> List.of(burger), model);

        controller.execute("P7D", "units");
        assertEquals(1, model.getState().getRows().size());

        controller.execute("P7D", "trending");
        assertTrue(model.getState().getRows().isEmpty());
        assertEquals("There is no previous data to compare to.", model.getState().getMessage());
        assertFalse(model.getState().isError());
    }

    @Test
    void salesFailingToLoadKeepsTheLastRankingOnScreen() {
        CompletedSale burger = new CompletedSale("sale-1", "truck-A", Instant.now().minus(Duration.ofDays(2)),
                List.of(new SaleLine("burger", "Burger", 1200, 1)));
        AtomicBoolean storageBroken = new AtomicBoolean(false);
        RankItemViewModel model = new RankItemViewModel();
        RankItemController controller = wholeFlow(truckId -> {
            if (storageBroken.get()) {
                throw new DataAccessException("Sales could not be loaded.");
            }
            return List.of(burger);
        }, model);
        controller.execute("P7D", "units");

        storageBroken.set(true);
        controller.execute("P1D", "units");

        // A load failure says nothing about the period, so the old ranking stays with the error.
        assertTrue(model.getState().isError());
        assertEquals("Sales could not be loaded.", model.getState().getMessage());
        assertEquals("Burger", model.getState().getRows().get(0).getItemName());
    }

    /** Wires the real Rank items classes around an in-memory sales store, logged in as truck-A. */
    private static RankItemController wholeFlow(CompletedSalesDataAccess sales, RankItemViewModel model) {
        CurrentSession session = new CurrentSession();
        session.logIn("owner-A", "truck-A");
        RankItemInteractor interactor = new RankItemInteractor(
                new RankItemDataAccessObject(sales), new RankItemPresenter(model));
        return new RankItemController(interactor, session);
    }

    // ---- View model and state ----

    @Test
    void viewModelNotifiesEveryListenerUntilItIsRemoved() {
        RankItemViewModel model = new RankItemViewModel();
        AtomicInteger first = new AtomicInteger();
        AtomicInteger second = new AtomicInteger();
        RankItemViewModelListener firstListener = first::incrementAndGet;
        model.addListener(firstListener);
        model.addListener(second::incrementAndGet);

        model.notifyStateChanged();
        model.removeListener(firstListener);
        model.notifyStateChanged();

        assertEquals(1, first.get());
        assertEquals(2, second.get());
    }

    @Test
    void aListenerCanRemoveItselfWhileBeingNotified() {
        // notifyStateChanged loops over a copy, so this must not throw.
        RankItemViewModel model = new RankItemViewModel();
        AtomicInteger calls = new AtomicInteger();
        model.addListener(new RankItemViewModelListener() {
            @Override
            public void stateChanged() {
                calls.incrementAndGet();
                model.removeListener(this);
            }
        });
        model.addListener(calls::incrementAndGet);

        model.notifyStateChanged();
        model.notifyStateChanged();

        // First round: both listeners. Second round: only the one that stayed.
        assertEquals(3, calls.get());
    }

    @Test
    void viewModelCanSwapInANewStateAndRejectsNull() {
        RankItemViewModel model = new RankItemViewModel();
        RankItemState replacement = new RankItemState();

        model.setState(replacement);

        assertTrue(model.getState() == replacement);
        assertThrows(NullPointerException.class, () -> model.setState(null));
        assertThrows(NullPointerException.class, () -> model.addListener(null));
    }

    @Test
    void stateKeepsAReadOnlyCopyOfTheRows() {
        RankItemState state = new RankItemState();
        List<RankItemRow> rows = new ArrayList<>();
        rows.add(new RankItemRow(1, "Taco", "12", "$28.50"));

        state.setRows(rows);
        rows.clear();

        // Changing the original list afterwards doesn't change the state...
        assertEquals(1, state.getRows().size());
        // ...and the state's own list can't be changed from outside.
        assertThrows(UnsupportedOperationException.class, () -> state.getRows().clear());
    }

    @Test
    void stateTreatsANullMessageAsEmpty() {
        RankItemState state = new RankItemState();

        state.fail(null);
        assertEquals("", state.getMessage());
        assertTrue(state.isError());

        state.succeed(null);
        assertEquals("", state.getMessage());
        assertFalse(state.isError());
    }
}
