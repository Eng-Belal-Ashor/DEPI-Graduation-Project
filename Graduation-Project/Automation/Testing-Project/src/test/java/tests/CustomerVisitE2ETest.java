package tests;

import org.testng.Assert;
import listeners.ExtentReportListener;
import org.testng.annotations.Listeners;
import org.testng.annotations.Test;
import pages.CustomersPage;
import pages.InvoicesPage;
import pages.SessionsPage;
import pages.ShiftsPage;

/**
 * Scenario 4 - A customer walks in: one visit, one invoice, and the invoice outlives the customer.
 *
 * admin adds a customer -> the customer shows up in the list -> the list can find them by phone and
 * by name -> a session is opened on a free table for that customer and paid in cash -> the visits
 * counter goes up by exactly one -> the invoice carries the right name, total and date -> the
 * customer is deleted and the invoice still holds its name and its total.
 *
 * That last step is the one worth automating: the app keeps the invoice after the customer record
 * is gone, and the name on it has to stay readable, otherwise the ledger stops being an archive.
 *
 * Every record is named with the run tag. The whole scenario runs inside try/finally: a run that
 * breaks in the middle closes the session and the shift it opened and deletes the customer it
 * created, so a failed run never leaves the workshop in a state that stops the next run from starting.
 */
@Listeners(ExtentReportListener.class)
public class CustomerVisitE2ETest extends BaseTest {

    private static final String ADMIN_EMAIL = "cash@test.com";
    private static final String ADMIN_PASSWORD = "testtest";
    private static final String OPENING_CASH = "200";

    @Test
    public void customerVisitRaisesTheCounterAndKeepsTheInvoice() {

        String suffix = String.valueOf(System.currentTimeMillis() % 1000000);
        String customerName = "عميل اختبار " + suffix;
        // 0109 + 7 digits keeps the number 11 digits long and unique per run
        String customerPhone = String.format("0109%07d", Long.parseLong(suffix));

        CustomersPage customersPage = new CustomersPage(driver);
        InvoicesPage invoicesPage = new InvoicesPage(driver);
        SessionsPage sessionsPage = new SessionsPage(driver);
        ShiftsPage shiftsPage = new ShiftsPage(driver);

        // Everything this run itself opens or creates, so the finally block closes or removes only
        // that and never a session, a shift or a customer that was already there.
        boolean shiftOpenedHere = false;
        boolean shiftClosed = false;
        boolean sessionOpenedHere = false;
        boolean sessionClosed = false;
        String sessionUrl = null;
        boolean customerCreated = false;
        boolean customerDeleted = false;
        int visitsBefore = -1;

        try {
            step("1. Login as the admin");
            // ---------- 1. Login as the admin ----------
            login(ADMIN_EMAIL, ADMIN_PASSWORD);
            Assert.assertFalse(isLoginErrorShown(), "Login was rejected for " + ADMIN_EMAIL);

            step("2. Make sure a shift is open");
            // ---------- 2. Make sure a shift is open ----------
            // A session cannot be opened without an open shift, so the run needs one; it does not
            // need one of its own. A shift left open by an earlier run is used as it is: the app
            // refuses to close a shift while any session is still open ("لا يمكن إغلاق الوردية قبل
            // إغلاق جميع الجلسات المفتوحة"), so closing one here would fail on exactly the runs that
            // need it most. Only a shift this run starts is closed again at the end.
            goTo("/shifts");
            if (!shiftsPage.hasActiveShift()) {
                shiftsPage.clickStartShiftNow();
                shiftsPage.enterOpeningCash(OPENING_CASH);
                shiftsPage.confirmStartShift();
                shiftsPage.waitForActiveShift();
                shiftOpenedHere = true;
            } else {
                System.out.println("[shift] a shift was already open, this run uses it and leaves it open");
            }
            Assert.assertTrue(shiftsPage.hasActiveShift(),
                    "There is no open shift, so no session can be opened");

            step("3. Add a customer with a unique name and phone");
            // ---------- 3. Add a customer with a unique name and phone ----------
            goTo("/customers");
            customersPage.clickAddCustomer();
            customersPage.enterCustomerName(customerName);
            customersPage.enterPhone(customerPhone);
            customersPage.submitCustomer();
            waitForToast("تم تسجيل العميل بنجاح");
            customerCreated = true;

            Assert.assertTrue(customersPage.isCustomerListed(customerName),
                    "The customer " + customerName + " is not in the customers list after adding them\n"
                            + customersPage.describeTable());
            String phoneCell = customersPage.getPhone(customerName);
            Assert.assertEquals(phoneCell, customerPhone,
                    "The list does not show the phone the customer was added with");
            visitsBefore = customersPage.getVisits(customerName);
            Assert.assertEquals(visitsBefore, 0,
                    "A customer that was just added already has " + visitsBefore + " visits");

            step("4. The customer can be found by phone, and only them");
            // ---------- 4. The customer can be found by phone, and only them ----------
            customersPage.searchCustomer(customerPhone);
            Assert.assertTrue(customersPage.isOnlyCustomerListed(customerName),
                    "Searching by the phone " + customerPhone + " did not leave exactly this customer\n"
                            + customersPage.describeTable());

            step("5. The customer can be found by name, and only them");
            // ---------- 5. The customer can be found by name, and only them ----------
            customersPage.clearSearch();
            customersPage.searchCustomer(customerName);
            Assert.assertTrue(customersPage.isOnlyCustomerListed(customerName),
                    "Searching by the name " + customerName + " did not leave exactly this customer\n"
                            + customersPage.describeTable());
            customersPage.clearSearch();

            step("6. Open a session on a free table for this customer");
            // ---------- 6. Open a session on a free table for this customer ----------
            goTo("/sessions");
            sessionsPage.clickNewSession();
            // the dialog only lists free tables, and a branch can be full or have no tables at
            // all, so the branch with a free table and then its first free table are picked
            sessionsPage.selectBranchWithFreeTable();
            sessionsPage.selectFirstFreeTable();
            sessionsPage.selectCustomer(customerPhone, customerName);
            sessionsPage.startSession();
            waitFor(20).until(d -> d.getCurrentUrl().contains("/sessions/"));
            sessionUrl = driver.getCurrentUrl();
            sessionOpenedHere = true;
            // the URL changes before the page paints, so wait for the customer card to be on screen
            Assert.assertTrue(sessionsPage.showsCustomer(customerName),
                    "The session page does not name the customer it was opened for. Page text was:\n"
                            + sessionsPage.getPageHeading());

            step("7. End the session and pay in cash");
            // ---------- 7. End the session and pay in cash ----------
            sessionsPage.clickPayAndCloseHeader();
            double total = sessionsPage.getTotalDue();
            Assert.assertTrue(total > 0, "The total due could not be read from the payment modal");
            sessionsPage.payCash();
            sessionsPage.confirmPayment();
            waitForToast("تم إغلاق الجلسة وتحصيل الفاتورة");
            waitForDialogToClose();
            sessionClosed = true;

            driver.get(sessionUrl);
            Assert.assertTrue(sessionsPage.isSessionClosed(), "The session did not close");

            step("8. The visits counter went up by exactly one");
            // ---------- 8. The visits counter went up by exactly one ----------
            goTo("/customers");
            customersPage.searchCustomer(customerPhone);
            int visitsAfter = customersPage.getVisits(customerName);
            Assert.assertEquals(visitsAfter, visitsBefore + 1,
                    "The visits counter of " + customerName + " did not rise by exactly one."
                            + "\nBefore the visit: " + visitsBefore + "\nAfter the visit: " + visitsAfter);

            step("9. The invoice carries the right customer, total and date");
            // ---------- 9. The invoice carries the right customer, total and date ----------
            goTo("/invoices");
            invoicesPage.search(customerName);
            // the ledger is refilled by a client-side request after the page paints, so wait for the
            // row instead of reading the table once, and put the measured delay in the run report
            long invoiceWaitMs = invoicesPage.waitForInvoiceOfCustomer(customerName, 15);
            finding("the invoice ledger showed the new invoice " + invoiceWaitMs
                    + " ms after the payment was collected (bounded wait: 15 s)");
            String invoiceNumber = invoicesPage.getFirstInvoiceNumberOfCustomer(customerName);
            Assert.assertTrue(invoiceNumber.startsWith("INV-"),
                    "The invoice number does not look like an invoice number: " + invoiceNumber);
            Assert.assertEquals(invoicesPage.getCustomerOfInvoice(invoiceNumber), customerName,
                    "The invoice does not carry the customer name. Row text: "
                            + invoicesPage.getInvoiceRowText(invoiceNumber));
            Assert.assertEquals(invoicesPage.getTotalOfInvoice(invoiceNumber), total, 0.01,
                    "The invoice total does not match what the payment modal charged (" + total + ")."
                            + " Row text: " + invoicesPage.getInvoiceRowText(invoiceNumber));
            Assert.assertEquals(invoicesPage.getDateOfInvoice(invoiceNumber),
                    invoicesPage.todayAsShownInTheList(),
                    "The invoice is not dated today. Row text: "
                            + invoicesPage.getInvoiceRowText(invoiceNumber));

            step("10. Delete the customer as the admin");
            // ---------- 10. Delete the customer as the admin ----------
            goTo("/customers");
            customersPage.searchCustomer(customerPhone);
            customersPage.clickDeleteCustomer(customerName);
            customersPage.confirmDelete();
            waitForToast("تم حذف العميل");
            customerDeleted = true;

            // The list under the search box can still be the copy the page fetched before the delete
            // landed, so the page is loaded again and the phone searched again before the customer is
            // declared gone. A fresh load reads the list the server really holds now.
            goTo("/customers");
            customersPage.searchCustomer(customerPhone);
            Assert.assertTrue(customersPage.waitForEmptyList(),
                    "The customer " + customerName + " is still in the customers list after deleting them\n"
                            + customersPage.describeTable());

            step("11. The invoice is still there, with its name and its total");
            // ---------- 11. The invoice is still there, with its name and its total ----------
            goTo("/invoices");
            // The ledger refetches after the deletion, so a single look is not evidence: poll it for a
            // bounded time, re-querying the page on every poll, and re-applying the filter each time.
            // One fresh read of the row, polled for up to 15 s: the ledger refetches after the
            // deletion, so the row can be there, go away and come back. The read takes the number, the
            // date, the customer and the total from the same element, so they always belong together.
            long startedAt = System.currentTimeMillis();
            String[] invoiceRow = invoicesPage.readInvoice(invoiceNumber, invoiceNumber, 15);
            finding("the invoice ledger showed " + invoiceNumber + " again "
                    + (System.currentTimeMillis() - startedAt) + " ms after its customer was deleted"
                    + " (bounded wait: 15 s)");
            Assert.assertEquals(invoiceRow[0], invoiceNumber,
                    "The row read for " + invoiceNumber + " carries a different number");
            Assert.assertEquals(invoiceRow[2], customerName,
                    "The invoice lost the customer name after the customer was deleted. Row: "
                            + String.join(" | ", invoiceRow));
            Assert.assertEquals(InvoicesPage.parseAmount(invoiceRow[3]), total, 0.01,
                    "The invoice total changed when its customer was deleted. Row: "
                            + String.join(" | ", invoiceRow));

            step("12. Close the shift, if this run opened it");
            // ---------- 12. Close the shift, if this run opened it ----------
            // A shift that was already open when the run started is left open: it is not this run's
            // to close, and closing it would book a drawer count the cashier did not make.
            if (shiftOpenedHere) {
                goTo("/shifts");
                shiftsPage.waitForActiveShift();
                shiftsPage.clickCloseDrawer();
                double expectedCash = shiftsPage.getExpectedCash();
                Assert.assertTrue(expectedCash > 0, "The expected cash could not be read from the close-shift modal");
                shiftsPage.enterActualCashAndConfirm(String.format(java.util.Locale.US, "%.2f", expectedCash));
                waitForToast("تم إنهاء الوردية");
                shiftClosed = true;
                Assert.assertFalse(shiftsPage.isShiftActive(), "The shift is still active after closing it");
            } else {
                System.out.println("[shift] the shift was already open before this run, so it is left open");
            }

            step("13. Logout");
            // ---------- 13. Logout ----------
            logout();
        } finally {
            cleanUpAfterFailure(sessionOpenedHere, sessionClosed, sessionUrl,
                    customerCreated, customerDeleted, customerName,
                    shiftOpenedHere, shiftClosed,
                    sessionsPage, shiftsPage, customersPage);
        }
    }

    /**
     * Closes or removes what THIS run created, in the same order the happy path uses, so a run that
     * breaks in the middle does not leave an open session, an open shift or a test customer behind.
     * Only things this run created are touched. Best effort: a cleanup failure is logged, never
     * thrown, so it cannot hide the real test failure.
     */
    private void cleanUpAfterFailure(boolean sessionOpenedHere, boolean sessionClosed, String sessionUrl,
                                     boolean customerCreated, boolean customerDeleted, String customerName,
                                     boolean shiftOpenedHere, boolean shiftClosed,
                                     SessionsPage sessionsPage, ShiftsPage shiftsPage,
                                     CustomersPage customersPage) {
        boolean anythingToClean = (sessionOpenedHere && !sessionClosed)
                || (customerCreated && !customerDeleted)
                || (shiftOpenedHere && !shiftClosed);
        if (!anythingToClean) {
            return;
        }
        try {
            // The happy path ends with a logout, so a failure can leave the browser signed out.
            clearLocalStorage();
            login(ADMIN_EMAIL, ADMIN_PASSWORD);
        } catch (RuntimeException e) {
            System.out.println("[cleanup] could not sign back in as the admin: " + e);
            return;
        }

        if (sessionOpenedHere && !sessionClosed && sessionUrl != null) {
            try {
                driver.get(sessionUrl);
                if (sessionsPage.isSessionStillOpen()) {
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

        if (customerCreated && !customerDeleted) {
            try {
                goTo("/customers");
                customersPage.searchCustomer(customerName);
                customersPage.clickDeleteCustomer(customerName);
                customersPage.confirmDelete();
                System.out.println("[cleanup] deleted the customer this run created: " + customerName);
            } catch (RuntimeException e) {
                System.out.println("[cleanup] could not delete the customer this run created ("
                        + customerName + "): " + e);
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
    }
}
