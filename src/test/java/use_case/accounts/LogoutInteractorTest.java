package use_case.accounts;

import org.junit.jupiter.api.Test;
import use_case.accounts.logout.LogoutDataAccessInterface;
import use_case.accounts.logout.LogoutInputData;
import use_case.accounts.logout.LogoutInteractor;
import use_case.accounts.logout.LogoutOutputData;
import use_case.shared.DataAccessException;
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
    void endsTheStoragesLoginTooAndStillLogsOutIfThatFails() {
        final int[] ended = {0};
        new LogoutInteractor(outputData -> result = outputData, new LogoutDataAccessInterface() {
            @Override
            public void endSession() {
                ended[0]++;
                throw new DataAccessException("offline");
            }
        }).execute(new LogoutInputData("talha"));
        assertEquals(1, ended[0]);
        assertEquals("talha", result.getUsername());
    }

    @Test
    void missingUsernameBecomesEmpty() {
        interactor.execute(null);
        assertEquals("", result.getUsername());
    }
}
