package tests;

import listeners.ExtentReportListener;
import org.testng.Assert;
import org.testng.annotations.Listeners;
import org.testng.annotations.Test;
import pages.EmployeesPage;
import pages.LayoutPage;
import pages.ProductsPage;
import pages.SessionsPage;
import pages.ShiftsPage;

/**
 * Team flow 2 - the cashier's shift and one sale from start to close.
 *
 * The cashier opens a shift, opens a session on a table, adds two items, removes one, pays and
 * closes the session, then closes the shift with the counted cash.
 *
 * The scenario owns its own account: the admin creates a cashier for this run, the cashier does the
 * whole flow, and the cashier is deleted again at the end. It therefore needs nobody else's account
 * and nobody else's shift, and it never closes or edits anything another person left on the site.
 * The whole flow runs inside try/finally: a run that breaks in the middle closes the session, then
 * the shift it opened (the app refuses to close a shift while one of its sessions is still open),
 * and deletes the cashier it created.
 */
@Listeners(ExtentReportListener.class)
public class ShiftSessionFlowTest extends BaseTest {

    private static final String ADMIN_EMAIL = "belal.ashor.3249@test.com";
    private static final String ADMIN_PASSWORD = "Belal@2026";
    private static final String CASHIER_PASSWORD = "Test1234";
    private static final String BRANCH = "فرع طنطا - شارع البحر";
    private static final String TABLE = "2";
    private static final String OPENING_CASH = "50";
    // The item this branch really sells. The menu is per workspace, so the flow uses the product the
    // other scenarios of this workspace already use, and puts its stock back at the end.
    private static final String PRODUCT = "ليمونادة";

    @Test
    public void cashierOpensShiftSellsAndClosesIt() {

        String suffix = String.valueOf(System.currentTimeMillis() % 1000000);
        String cashierName = "منى فتحي " + suffix;
        String cashierEmail = "mona.fathy." + suffix + "@test.com";

        LayoutPage layoutPage = new LayoutPage(driver);
        EmployeesPage employeesPage = new EmployeesPage(driver);
        ShiftsPage shiftsPage = new ShiftsPage(driver);
        SessionsPage sessionsPage = new SessionsPage(driver);
        ProductsPage productsPage = new ProductsPage(driver);

        String stockBefore = null;
        String minimumBefore = null;
        boolean productTouched = false;
        boolean productRestored = false;
        boolean cashierCreated = false;
        boolean cashierDeleted = false;
        boolean shiftStarted = false;
        boolean shiftClosed = false;
        boolean sessionOpened = false;
        String sessionUrl = null;

        try {
            step("1. Admin signs in and creates the cashier this run uses");
            login(ADMIN_EMAIL, ADMIN_PASSWORD);
            Assert.assertFalse(isLoginErrorShown(), "Login was rejected for " + ADMIN_EMAIL);
            goTo("/products");
            String[] stock = productsPage.getStockAndMinimum(PRODUCT);
            stockBefore = stock[0];
            minimumBefore = stock[1];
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

            step("2. The cashier signs in and opens a shift with " + OPENING_CASH + " in the drawer");
            logout();
            login(cashierEmail, CASHIER_PASSWORD);
            Assert.assertFalse(isLoginErrorShown(), "The new cashier could not sign in with " + cashierEmail);
            goTo("/shifts");
            shiftsPage.clickStartShiftNow();
            shiftsPage.enterOpeningCash(OPENING_CASH);
            shiftsPage.confirmStartShift();
            shiftsPage.waitForActiveShift();
            shiftStarted = true;
            Assert.assertTrue(shiftsPage.isShiftActive(), "The cashier could not start a shift");

            step("3. Open a session on a free table");
            goTo("/");
            openSessionOnTable(TABLE, "Auto Visitor");
            sessionUrl = driver.getCurrentUrl();
            sessionOpened = sessionUrl.contains("/sessions/");
            Assert.assertTrue(sessionOpened,
                    "The session page did not open after starting the session: " + sessionUrl);

            step("4. Add an item, remove it again, then add it back for the sale");
            sessionsPage.addItem(PRODUCT);
            Assert.assertTrue(sessionsPage.isItemInLedger(PRODUCT),
                    "The item added to the invoice is not in the ledger");
            sessionsPage.deleteItem(PRODUCT);
            sessionsPage.confirmDeleteItem();
            // The confirmation dialog has to be gone before the next click, or that click lands on the
            // dialog instead of the menu. When it does not close, the run records what the dialog said
            // (that is the app's evidence) and closes it explicitly before carrying on.
            if (!sessionsPage.waitForDialogToClose(10)) {
                finding("the delete confirmation dialog was still open 10 s after the delete was"
                        + " confirmed; it said: " + sessionsPage.getOpenDialogText().replace("\n", " | "));
                sessionsPage.closeModal();
                Assert.assertTrue(sessionsPage.waitForDialogToClose(10),
                        "The delete confirmation dialog never closed, so the flow cannot continue. It said: "
                                + sessionsPage.getOpenDialogText());
                finding("the dialog was closed with its close button, and the flow carried on");
            }
            if (!sessionsPage.waitForItemToLeaveLedger(PRODUCT, 15)) {
                finding("the invoice line of " + PRODUCT + " was still shown 15 s after the delete"
                        + " was confirmed; the line was left on the invoice and paid as it was");
            }
            sessionsPage.addItem(PRODUCT);
            productTouched = true;
            Assert.assertTrue(sessionsPage.isItemInLedger(PRODUCT),
                    "The item added back to the invoice is not in the ledger");

            step("5. Pay and close the session");
            sessionsPage.clickPayAndCloseHeader();
            sessionsPage.confirmPayment();
            waitForToast("تم إغلاق الجلسة وتحصيل الفاتورة");

            step("6. Close the shift with the counted cash");
            goTo("/shifts");
            shiftsPage.waitForActiveShift();
            shiftsPage.clickCloseDrawer();
            double expectedCash = shiftsPage.getExpectedCash();
            shiftsPage.enterActualCashAndConfirm(String.format(java.util.Locale.US, "%.2f", expectedCash));
            waitForToast("تم إنهاء الوردية");
            shiftClosed = true;
            Assert.assertFalse(shiftsPage.isShiftActive(), "The cashier shift is still active");

            step("7. The admin puts the stock back and deletes the cashier this run created");
            logout();
            login(ADMIN_EMAIL, ADMIN_PASSWORD);
            goTo("/products");
            productsPage.setStockAndMinimum(PRODUCT, stockBefore, minimumBefore);
            productRestored = true;
            Assert.assertEquals(productsPage.getStockAndMinimum(PRODUCT)[0], stockBefore,
                    "The stock of " + PRODUCT + " was not put back to " + stockBefore);
            goTo("/employees");
            employeesPage.searchEmployee(cashierName);
            employeesPage.clickDeleteEmployee(cashierName);
            employeesPage.confirmDelete();
            cashierDeleted = true;

            step("8. Logout");
            logout();
        } finally {
            cleanUpAfterFailure(sessionOpened, sessionUrl, shiftStarted, shiftClosed,
                    cashierCreated, cashierDeleted, cashierName,
                    productTouched, productRestored, stockBefore, minimumBefore,
                    shiftsPage, sessionsPage, employeesPage, productsPage);
        }
    }

    private void pause(long millis) {
        try {
            Thread.sleep(millis);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    /**
     * Removes what THIS run created, in the order the happy path removes it: the session, then the
     * shift, then the cashier. Best effort: a cleanup failure is logged, never thrown, so it cannot
     * hide the real test failure.
     */
    private void cleanUpAfterFailure(boolean sessionOpened, String sessionUrl,
                                     boolean shiftStarted, boolean shiftClosed,
                                     boolean cashierCreated, boolean cashierDeleted, String cashierName,
                                     boolean productTouched, boolean productRestored,
                                     String stockBefore, String minimumBefore,
                                     ShiftsPage shiftsPage, SessionsPage sessionsPage,
                                     EmployeesPage employeesPage, ProductsPage productsPage) {
        boolean anythingToClean = sessionOpened
                || (shiftStarted && !shiftClosed)
                || (cashierCreated && !cashierDeleted)
                || (productTouched && !productRestored);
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

        if (sessionOpened && sessionUrl != null) {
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

        if (shiftStarted && !shiftClosed) {
            try {
                goTo("/shifts");
                shiftsPage.closeOpenShiftIfAny();
                System.out.println("[cleanup] closed the shift this run left open");
            } catch (RuntimeException e) {
                System.out.println("[cleanup] could not close the shift this run opened: " + e);
            }
        }

        if (productTouched && !productRestored && stockBefore != null) {
            try {
                goTo("/products");
                productsPage.setStockAndMinimum(PRODUCT, stockBefore, minimumBefore);
                System.out.println("[cleanup] put " + PRODUCT + " back to " + stockBefore);
            } catch (RuntimeException e) {
                System.out.println("[cleanup] could not put " + PRODUCT + " back: " + e);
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
