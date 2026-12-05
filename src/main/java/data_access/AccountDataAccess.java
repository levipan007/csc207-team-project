package data_access;

import use_case.accounts.login.LoginDataAccessInterface;
import use_case.accounts.sign_up.SignUpDataAccessInterface;

/** Everything the account use cases need, so JSON could later be swapped for Supabase in one place. */
public interface AccountDataAccess extends SignUpDataAccessInterface, LoginDataAccessInterface {
}
