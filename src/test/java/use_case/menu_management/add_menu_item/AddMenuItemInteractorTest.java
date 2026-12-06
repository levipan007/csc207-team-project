package use_case.menu_management.add_menu_item;

import entity.MenuItem;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;
import use_case.menu_management.menu.MenuTestSupport.FakeDataAccess;
import use_case.menu_management.menu.MenuTestSupport.RecordingPresenter;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AddMenuItemInteractorTest {
    private FakeDataAccess data;
    private RecordingPresenter presenter;
    private AddMenuItemInteractor interactor;

    @BeforeEach void setUp() {
        data = new FakeDataAccess();
        presenter = new RecordingPresenter();
        interactor = new AddMenuItemInteractor(data, presenter);
    }

    private AddMenuItemInputData input(String price) {
        return input("new-id", price);
    }

    private AddMenuItemInputData input(String id, String price) {
        return new AddMenuItemInputData("truck-1", id, " Burger ", " Fresh ", price, " burger.png ");
    }

    @Test void savesValidItemAndReportsItsValues() {
        interactor.execute(input("8.99"));
        presenter.assertSuccess();
        assertEquals(1, data.saveCalls);
        assertEquals(1, data.items.size());
        assertEquals(899, data.items.get("new-id").getPriceCents());
        assertEquals("Other", data.items.get("new-id").getCategory());
        assertEquals(0, data.items.get("new-id").getPrepTimeMinutes());
        assertEquals("new-id", presenter.item.getId());
        assertEquals("truck-1", presenter.item.getTruckId());
        assertEquals("Burger", presenter.item.getName());
        assertEquals("Fresh", presenter.item.getDescription());
        assertEquals(899, presenter.item.getPriceCents());
        assertEquals("burger.png", presenter.item.getImageReference());
        assertTrue(presenter.item.isAvailable());
        assertFalse(presenter.item.isArchived());
    }

    @ParameterizedTest
    @CsvSource({"Tacos, '', Tacos, 0", "'', 5, Other, 5"})
    void defaultsOnlyTheDetailLeftBlank(String category, String prepTime,
                                        String expectedCategory, int expectedMinutes) {
        interactor.execute(taco(category, prepTime));

        presenter.assertSuccess();
        MenuItem saved = data.items.get("taco");
        assertEquals(expectedCategory, saved.getCategory());
        assertEquals(expectedMinutes, saved.getPrepTimeMinutes());
    }

    @ParameterizedTest @NullAndEmptySource
    @ValueSource(strings = {"  ", "abc", "0", "-0.01", "1.001", "1.000", "92233720368547758.08"})
    void rejectsInvalidPriceWithoutSaving(String price) {
        interactor.execute(input(price));
        presenter.assertFailure();
        assertEquals(0, data.saveCalls);
        assertTrue(data.items.isEmpty());
    }

    @Test void convertsDecimalExactlyAndAcceptsMaximumRepresentableCents() {
        interactor.execute(input("0.10"));
        presenter.assertSuccess();
        assertEquals(10, presenter.item.getPriceCents());
        RecordingPresenter second = new RecordingPresenter();
        new AddMenuItemInteractor(data, second)
                .execute(input("max-id", "92233720368547758.07"));
        second.assertSuccess();
        assertEquals(Long.MAX_VALUE, second.item.getPriceCents());
    }

    @Test void rejectsMissingNameAndTruck() {
        interactor.execute(new AddMenuItemInputData("truck-1", "new-id", " ", "", "1", ""));
        presenter.assertFailure();
        assertEquals(0, data.saveCalls);
        RecordingPresenter second = new RecordingPresenter();
        new AddMenuItemInteractor(data, second).execute(
                new AddMenuItemInputData(null, "new-id", "Soup", "", "1", ""));
        second.assertFailure();
        assertEquals(0, data.saveCalls);
    }

    @Test void absentRequestProducesFailureCallback() {
        interactor.execute(null);
        presenter.assertFailure();
        assertEquals(0, data.saveCalls);
    }

    @Test void failedSaveNeverReportsSuccess() {
        data.failSave = true;
        interactor.execute(input("8.99"));
        presenter.assertFailure();
        assertEquals(1, data.saveCalls);
        assertTrue(data.items.isEmpty());
    }

    @Test void retryReportsTheStoredItemAndKeepsLaterPriceChanges() {
        interactor.execute(input("8.99"));
        data.save(data.items.get("new-id").withDetails("Burger", "Fresh", 950, "burger.png"));

        interactor.execute(input("8.99"));

        assertEquals(1, data.items.size());
        assertEquals(950, presenter.item.getPriceCents());
    }

    @Test void retryComparesTheSavedCategoryAndPrepTimeWithoutOverwritingThem() {
        AddMenuItemInputData original = taco(" Tacos ", " 5 ");
        interactor.execute(original);
        assertTrue(presenter.addMatchesForm);
        assertEquals("Tacos", data.items.get("taco").getCategory());
        assertEquals(5, data.items.get("taco").getPrepTimeMinutes());

        interactor.execute(taco("Bowls", "5"));
        assertFalse(presenter.addMatchesForm);
        interactor.execute(taco("Tacos", "7"));
        assertFalse(presenter.addMatchesForm);
        interactor.execute(taco("Tacos", "5"));
        assertTrue(presenter.addMatchesForm);
        assertEquals(1, data.saveCalls);
    }

    @ParameterizedTest
    @ValueSource(strings = {"-1", "2.5", "five", "2147483648"})
    void rejectsInvalidPrepTimeBeforeSaving(String prepTime) {
        interactor.execute(taco("Tacos", prepTime));
        presenter.assertFailure();
        assertEquals(0, data.saveCalls);
    }

    private static AddMenuItemInputData taco(String category, String prepTime) {
        return new AddMenuItemInputData("truck-1", "taco", "Chicken Taco", "", "5.00", "", category, prepTime);
    }

    @Test void duplicateNamesAreAllowedWhenIdsDiffer() {
        interactor.execute(input("first-id", "1"));
        interactor.execute(input("second-id", "1"));
        assertEquals(2, presenter.successes);
        assertEquals(0, presenter.failures);
        assertEquals(2, data.items.size());
    }
}
