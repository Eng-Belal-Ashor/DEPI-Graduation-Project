package tests;

import listeners.ExtentReportListener;
import org.testng.Assert;
import org.testng.annotations.Listeners;
import org.testng.annotations.Test;
import pages.EmployeesPage;
import pages.LayoutPage;
import pages.SessionsPage;
import pages.ShiftsPage;

/**
 * Scenario - a session cannot start before the employee opens a shift.
 *
 * The admin creates a cashier, the cashier signs in with no shift open, and the new-session dialog
 * refuses the session: it shows "لا توجد وردية نشطة" and keeps its start button disabled. The
 * cashier then opens a shift and the same dialog opens the session.
 *
 * Everything the run creates is removed at the end, and again in the finally block if the run
 * breaks in the middle: the session is paid and closed, the shift is closed with the cash the
 * dialog itself expects, and the cashier is deleted. Nothing that was already on the site is touched.
 */
@Listeners(ExtentReportListener.class)
public class ShiftGuardE2ETest extends BaseTest {

    private static final String ADMIN_EMAIL = "belal.ashor.3249@test.com";
    private static final String ADMIN_PASSWORD = "Belal@2026";
    private static final String CASHIER_PASSWORD = "Test1234";
    private static final String BRANCH = "فرع طنطا - شارع البحر";
    private static final String TABLE = "2";
    private static final String OPENING_CASH = "0";

    @Test
    public void sessionIsRefusedUntilTheCashierOpensAShift() {

        String suffix = String.valueOf(System.currentTimeMillis() % 1000000);
        String cashierName = "سالي مجدي " + suffix;
        String cashierEmail = "sally.magdy." + suffix + "@test.com";

        LayoutPage layoutPage = new LayoutPage(driver);
        EmployeesPage employeesPage = new EmployeesPage(driver);
        SessionsPage sessionsPage = new SessionsPage(driver);
        ShiftsPage shiftsPage = new ShiftsPage(driver);

        boolean cashierCreated = false;
        boolean cashierDeleted = false;
        boolean shiftOpenedHere = false;
        boolean shiftClosed = false;
        boolean sessionOpenedHere = false;
        String sessionUrl = null;

        try {
            step("1. Admin signs in");
            login(ADMIN_EMAIL, ADMIN_PASSWORD);
            Assert.assertFalse(isLoginErrorShown(), "Login was rejected for " + ADMIN_EMAIL);

            step("2. The admin creates a cashier who has not opened a shift");
            goTo("/employees");
            employeesPage.clickAddEmployee();
            employeesPage.enterEmployeeName(cashierName);
            employeesPage.enterEmail(cashierEmail);
            employeesPage.enterPassword(CASHIER_PASSWORD);
            employeesPage.selectRole("كاشير");
            employeesPage.selectBranch(BRANCH);
            employeesPage.submitEmployeeModal();
            waitForToast("تم إضافة موظف جديد");
            cashierCreated = true;

            step("3. The cashier signs in");
            logout();
            login(cashierEmail, CASHIER_PASSWORD);
            Assert.assertFalse(isLoginErrorShown(), "The new cashier could not sign in with " + cashierEmail);

            step("4. Opening a session is refused while no shift is open");
            goTo("/sessions");
            sessionsPage.clickNewSession();
            Assert.assertTrue(sessionsPage.isShiftGuardWarningShown(),
                    "The new-session dialog did not warn that there is no active shift. Dialog text:\n"
                            + sessionsPage.getNewSessionDialogText());
            Assert.assertTrue(sessionsPage.isStartSessionButtonDisabled(),
                    "The start button is still enabled without a shift. Dialog text:\n"
                            + sessionsPage.getNewSessionDialogText());
            sessionsPage.cancelModal();
            waitForDialogToClose();

            step("5. The cashier opens a shift with " + OPENING_CASH + " in the drawer");
            goTo("/shifts");
            shiftsPage.clickStartShiftNow();
            shiftsPage.enterOpeningCash(OPENING_CASH);
            shiftsPage.confirmStartShift();
            shiftsPage.waitForActiveShift();
            shiftOpenedHere = true;
            Assert.assertTrue(shiftsPage.isShiftActive(), "The cashier could not start a shift");

            step("6. The same dialog now opens a session");
            goTo("/");
            openSessionOnTable(TABLE, "E2E Shift Guest");
            sessionUrl = driver.getCurrentUrl();
            sessionOpenedHere = sessionUrl.contains("/sessions/");
            Assert.assertTrue(sessionOpenedHere,
                    "The session did not open after the shift was started: " + sessionUrl);

            step("7. Cleanup: close the session, close the shift, delete the cashier");
            sessionsPage.clickPayAndCloseHeader();
            sessionsPage.payCash();
            sessionsPage.confirmPayment();
            waitForToast("تم إغلاق الجلسة وتحصيل الفاتورة");

            goTo("/shifts");
            shiftsPage.waitForActiveShift();
            shiftsPage.clickCloseDrawer();
            double expectedCash = shiftsPage.getExpectedCash();
            shiftsPage.enterActualCashAndConfirm(String.format(java.util.Locale.US, "%.2f", expectedCash));
            waitForToast("تم إنهاء الوردية");
            shiftClosed = true;
            Assert.assertFalse(shiftsPage.isShiftActive(), "The cashier shift is still active");

            logout();
            login(ADMIN_EMAIL, ADMIN_PASSWORD);
            goTo("/employees");
            employeesPage.searchEmployee(cashierName);
            employeesPage.clickDeleteEmployee(cashierName);
            employeesPage.confirmDelete();
            cashierDeleted = true;

            logout();
        } finally {
            cleanUpAfterFailure(sessionOpenedHere, sessionUrl, shiftOpenedHere, shiftClosed,
                    cashierCreated, cashierDeleted, cashierName,
                    shiftsPage, sessionsPage, employeesPage);
        }
    }

    /**
     * Removes what THIS run created, in the order the happy path removes it: the session, then the
     * shift, then the cashier. Only things this run created are touched, and a cleanup failure is
     * logged instead of replacing the real test failure.
     */
    private void cleanUpAfterFailure(boolean sessionOpenedHere, String sessionUrl,
                                     boolean shiftOpenedHere, boolean shiftClosed,
                                     boolean cashierCreated, boolean cashierDeleted, String cashierName,
                                     ShiftsPage shiftsPage, SessionsPage sessionsPage,
                                     EmployeesPage employeesPage) {
        boolean anythingToClean = sessionOpenedHere
                || (shiftOpenedHere && !shiftClosed)
                || (cashierCreated && !cashierDeleted);
        if (!anythingToClean) {
            return;
        }
        try {
            clearLocalStorage();
            login(ADMIN_EMAIL, ADMIN_PASSWORD);
        } catch (RuntimeException e) {
            System.out.println("[cleanup] could not sign back in as the admin: " + e);
            return;
        }

        if (sessionOpenedHere && sessionUrl != null) {
            try {
                driver.get(sessionUrl);
                if (!sessionsPage.isSessionClosed()) {
                    sessionsPage.clickPayAndCloseHeader();
                    sessionsPage.payCash();
                    sessionsPage.confirmPayment();
                    waitForToast("تم إغلاق الجلسة وتحصيل الفاتورة");
                    System.out.println("[cleanup] closed the session this run left open: " + sessionUrl);
                }
            } catch (RuntimeException e) {
                System.out.println("[cleanup] could not close the session this run opened (" + sessionUrl + "): " + e);
            }
        }

        if (shiftOpenedHere && !shiftClosed) {
            try {
                goTo("/shifts");
                shiftsPage.closeOpenShiftIfAny();
                System.out.println("[cleanup] closed the shift this run left open");
            } catch (RuntimeException e) {
                System.out.println("[cleanup] could not close the shift this run opened: " + e);
            }
        }

        if (cashierCreated && !cashierDeleted) {
            try {
                goTo("/employees");
                employeesPage.searchEmployee(cashierName);
                employeesPage.clickDeleteEmployee(cashierName);
                employeesPage.confirmDelete();
                System.out.println("[cleanup] deleted the cashier this run created: " + cashierName);
            } catch (RuntimeException e) {
                System.out.println("[cleanup] could not delete the cashier this run created ("
                        + cashierName + "): " + e);
            }
        }
    }
}
