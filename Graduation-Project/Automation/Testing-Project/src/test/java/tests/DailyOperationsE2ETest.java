package tests;

import org.testng.Assert;
import listeners.ExtentReportListener;
import org.testng.annotations.Listeners;
import org.testng.annotations.Test;
import pages.LayoutPage;
import pages.ProductsPage;
import pages.SessionsPage;
import pages.ShiftsPage;

import java.util.Locale;

/**
 * Scenario 1 - Full daily operations and cash cycle.
 *
 * login -> open shift with an opening float -> open a session on a free table ->
 * add a product (stock must drop) -> move the session to another table ->
 * close the session and pay -> close the shift with the counted cash.
 *
 * Every step ends with an assertion on the visible result, not only on the action succeeding.
 *
 * The whole scenario runs inside try/finally: a run that breaks in the middle closes whatever it
 * opened (its session, its shift) and puts the product back, so a failed run never leaves the
 * workspace in a state that stops the next run from starting.
 */
@Listeners(ExtentReportListener.class)
public class DailyOperationsE2ETest extends BaseTest {

    private static final String EMAIL = "belal.ashor.3249@test.com";
    private static final String PASSWORD = "Belal@2026";

    private static final String OPENING_CASH = "500";
    private static final String TABLE_FROM = "2";
    private static final String TABLE_TO = "3";
    private static final String PRODUCT = "ليمونادة";
    private static final String GUEST = "E2E Guest";

    @Test
    public void fullDailyOperationsAndCashCycle() {

        LayoutPage layoutPage = new LayoutPage(driver);
        ShiftsPage shiftsPage = new ShiftsPage(driver);
        SessionsPage sessionsPage = new SessionsPage(driver);
        ProductsPage productsPage = new ProductsPage(driver);

        // Everything this run itself opens or changes, so the finally block closes only that and
        // never a session, a shift or a value that was already there when the run started.
        boolean shiftOpenedHere = false;
        boolean shiftClosed = false;
        boolean sessionOpenedHere = false;
        String sessionUrl = null;
        String stockBefore = null;
        String minimumBefore = null;
        boolean productRestored = false;

        try {
            step("1. Login");
            // ---------- 1. Login ----------
            login(EMAIL, PASSWORD);
            Assert.assertFalse(isLoginErrorShown(), "Login was rejected for " + EMAIL);

            step("2. Start from a known state, then start the shift");
            // ---------- 2. Start from a known state, then start the shift ----------
            // The start button only exists while no shift is open, so a shift left open by an
            // earlier run is closed first (with the expected cash, so no difference is booked).
            goTo("/shifts");
            if (shiftsPage.hasActiveShift()) {
                // An earlier run that was interrupted can leave its shift open. It is closed here, with
                // the cash the dialog itself expects, so this run starts from a clean state without
                // anyone touching the site by hand. The app refuses to close a shift that still has an
                // open session, so the failure below names that instead of looking like a mystery.
                String openShift = shiftsPage.getFirstRowText().replace("\n", " | ");
                shiftsPage.closeOpenShiftIfAny();
                finding("a shift left open before this run was closed first: " + openShift);
            }
            Assert.assertFalse(shiftsPage.isShiftActive(),
                    "A shift is still open, so the scenario cannot start from a clean state. The app only"
                            + " closes a shift that has no open session left; close any open session first.");
            shiftsPage.clickStartShiftNow();
            shiftsPage.enterOpeningCash(OPENING_CASH);
            shiftsPage.confirmStartShift();
            shiftsPage.waitForActiveShift();
            shiftOpenedHere = true;
            Assert.assertTrue(shiftsPage.isShiftActive(), "The shift did not start");

            step("3. Stock before the sale");
            // ---------- 3. Stock before the sale ----------
            goTo("/products");
            Assert.assertTrue(productsPage.isProductListed(PRODUCT),
                    "The product " + PRODUCT + " is not in the products list\n" + productsPage.describeTable());
            // read the numbers from the edit form: the row shows "37 كوب", which is harder to compare
            String[] productBefore = productsPage.getStockAndMinimum(PRODUCT);
            stockBefore = productBefore[0];
            minimumBefore = productBefore[1];

            step("4. Open a session on a free table");
            // ---------- 4. Open a session on a free table ----------
            goTo("/");
            Assert.assertFalse(isTableOccupied(TABLE_FROM),
                    "Table " + TABLE_FROM + " was already occupied before the test");
            openSessionOnTable(TABLE_FROM, GUEST);
            sessionUrl = driver.getCurrentUrl();
            sessionOpenedHere = sessionUrl.contains("/sessions/");
            Assert.assertTrue(sessionOpenedHere,
                    "The session page did not open, current url: " + sessionUrl);

            step("5. Add a product to the order");
            // ---------- 5. Add a product to the order ----------
            sessionsPage.addItem(PRODUCT);
            waitForToast("تم إضافة الصنف للفاتورة");
            Assert.assertTrue(sessionsPage.isItemInLedger(PRODUCT),
                    "The product " + PRODUCT + " was not added to the invoice");

            step("6. Stock was decremented");
            // ---------- 6. Stock was decremented ----------
            goTo("/products");
            String stockAfter = productsPage.getStockAndMinimum(PRODUCT)[0];
            Assert.assertEquals(stockAfter, String.valueOf(Integer.parseInt(stockBefore) - 1),
                    "The stock of " + PRODUCT + " did not drop by exactly one after adding it to an order."
                            + "\nBefore: " + stockBefore + "\nAfter: " + stockAfter);

            step("7. The table became occupied");
            // ---------- 7. The table became occupied ----------
            goTo("/");
            Assert.assertTrue(isTableOccupied(TABLE_FROM),
                    "Table " + TABLE_FROM + " did not become occupied after opening the session");

            step("8. Move the session to another table");
            // ---------- 8. Move the session to another table ----------
            driver.get(sessionUrl);
            sessionsPage.clickTransferTable();
            sessionsPage.selectTransferTable(TABLE_TO);
            sessionsPage.confirmTransfer();
            waitForDialogToClose();

            goTo("/");
            Assert.assertFalse(isTableOccupied(TABLE_FROM),
                    "Table " + TABLE_FROM + " is still occupied after the transfer");
            Assert.assertTrue(isTableOccupied(TABLE_TO),
                    "Table " + TABLE_TO + " is not occupied after the transfer");

            step("9. Close the session and collect payment");
            // ---------- 9. Close the session and collect payment ----------
            driver.get(sessionUrl);
            sessionsPage.clickPayAndCloseHeader();
            double total = sessionsPage.getTotalDue();
            Assert.assertTrue(total > 0, "The total due could not be read from the payment modal");
            sessionsPage.payCash();
            sessionsPage.confirmPayment();
            waitForToast("تم إغلاق الجلسة وتحصيل الفاتورة");

            driver.get(sessionUrl);
            Assert.assertTrue(sessionsPage.isSessionClosed(), "The session did not close");

            step("10. The table is free again");
            // ---------- 10. The table is free again ----------
            goTo("/");
            Assert.assertFalse(isTableOccupied(TABLE_TO),
                    "Table " + TABLE_TO + " is still occupied after closing the session");

            step("11. Close the shift with the counted cash");
            // ---------- 11. Close the shift with the counted cash ----------
            goTo("/shifts");
            shiftsPage.waitForActiveShift();
            shiftsPage.clickCloseDrawer();
            double expectedCash = shiftsPage.getExpectedCash();
            Assert.assertTrue(expectedCash > 0, "The expected cash could not be read from the close-shift modal");

            shiftsPage.enterActualCashAndConfirm(String.format(Locale.US, "%.2f", expectedCash));
            waitForToast("تم إنهاء الوردية");
            shiftClosed = true;

            String firstRow = shiftsPage.getFirstRowText();
            Assert.assertTrue(firstRow.contains("مغلق"),
                    "The closed shift row does not show the closed status. Row text: " + firstRow);
            Assert.assertFalse(shiftsPage.isShiftActive(), "The shift is still active after closing it");

            step("12. The product is back the way it was");
            // ---------- 12. The product is back the way it was ----------
            // The sale itself stays in the records (the app cannot delete a closed session or invoice),
            // but the stock the run used is put back, so the next run starts from the same numbers.
            goTo("/products");
            productsPage.setStockAndMinimum(PRODUCT, stockBefore, minimumBefore);
            productRestored = true;
            String[] productRestoredValues = productsPage.getStockAndMinimum(PRODUCT);
            Assert.assertEquals(productRestoredValues[0], stockBefore,
                    "The stock of " + PRODUCT + " was not put back to " + stockBefore);
            Assert.assertEquals(productRestoredValues[1], minimumBefore,
                    "The minimum of " + PRODUCT + " was not put back to " + minimumBefore);

            step("13. Logout");
            // ---------- 13. Logout ----------
            logout();
        } finally {
            cleanUpAfterFailure(sessionOpenedHere, sessionUrl, shiftOpenedHere, shiftClosed,
                    stockBefore, minimumBefore, productRestored, shiftsPage, sessionsPage, productsPage);
        }
    }

    /**
     * Closes whatever THIS run opened, in the same order the happy path uses, so a run that breaks
     * in the middle does not leave an open session, an open shift or a changed product behind.
     * Only things this run created are touched: a session or a shift that was already there before
     * the run started is left alone. Best effort: a cleanup failure is logged, never thrown, so it
     * cannot hide the real test failure.
     */
    private void cleanUpAfterFailure(boolean sessionOpenedHere, String sessionUrl,
                                     boolean shiftOpenedHere, boolean shiftClosed,
                                     String stockBefore, String minimumBefore, boolean productRestored,
                                     ShiftsPage shiftsPage, SessionsPage sessionsPage,
                                     ProductsPage productsPage) {
        boolean anythingToClean = sessionOpenedHere
                || (shiftOpenedHere && !shiftClosed)
                || (stockBefore != null && minimumBefore != null && !productRestored);
        if (!anythingToClean) {
            return;
        }
        try {
            // The happy path ends with a logout, so a failure can leave the browser signed out.
            clearLocalStorage();
            login(EMAIL, PASSWORD);
        } catch (RuntimeException e) {
            System.out.println("[cleanup] could not sign back in as " + EMAIL + ": " + e);
        }

        if (sessionOpenedHere && sessionUrl != null) {
            try {
                driver.get(sessionUrl);
                if (!sessionsPage.isSessionClosed()) {
                    // pay it in cash so the table frees up and the sale lands in the shift
                    sessionsPage.clickPayAndCloseHeader();
                    sessionsPage.getTotalDue();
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
                // only reached when this run started the shift, so any open shift now is this one
                goTo("/shifts");
                shiftsPage.closeOpenShiftIfAny();
                System.out.println("[cleanup] closed the shift this run left open");
            } catch (RuntimeException e) {
                System.out.println("[cleanup] could not close the shift this run opened: " + e);
            }
        }

        if (stockBefore != null && minimumBefore != null && !productRestored) {
            try {
                goTo("/products");
                productsPage.setStockAndMinimum(PRODUCT, stockBefore, minimumBefore);
                System.out.println("[cleanup] put " + PRODUCT + " back to " + stockBefore
                        + " / " + minimumBefore);
            } catch (RuntimeException e) {
                System.out.println("[cleanup] could not put " + PRODUCT + " back to " + stockBefore
                        + " / " + minimumBefore + ": " + e);
            }
        }
    }
}
