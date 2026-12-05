package use_case.accounts;

import org.junit.jupiter.api.Test;
import use_case.accounts.logout.LogoutInputData;
import use_case.accounts.logout.LogoutInteractor;
import use_case.accounts.logout.LogoutOutputData;
import static org.junit.jupiter.api.Assertions.assertEquals;

class LogoutInteractorTest {
    private LogoutOutputData result;
    private final LogoutInteractor interactor = new LogoutInteractor(outputData -> result = outputData);

    @Test
    void sendsTheUsernameToThePresenter() {
        interactor.execute(new LogoutInputData("talha"));
        assertEquals("talha", result.getUsername());
    }

    @Test
    void missingUsernameBecomesEmpty() {
        interactor.execute(null);
        assertEquals("", result.getUsername());
    }
}
