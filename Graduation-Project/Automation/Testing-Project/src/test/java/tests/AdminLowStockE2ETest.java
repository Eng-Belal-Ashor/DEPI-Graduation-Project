package tests;

import org.openqa.selenium.By;
import org.testng.Assert;
import listeners.ExtentReportListener;
import org.testng.annotations.Listeners;
import org.testng.annotations.Test;
import pages.EmployeesPage;
import pages.LayoutPage;
import pages.NotificationsPage;
import pages.ProductsPage;
import pages.SessionsPage;
import pages.ShiftsPage;

/**
 * Scenario 2 - Admin setup, role switch and the low-stock alert.
 *
 * admin sets a product to a small quantity and a minimum threshold, creates a cashier,
 * signs in as that cashier, sells enough units to drop the product below its threshold,
 * then signs back in as the admin and checks the low-stock badge and the notification.
 *
 * The product is a fixed one that every run reuses: the app refuses to delete a product that
 * already has sales, so creating a new one each run would pile products up. Each run puts it back
 * to 5 in stock with a minimum of 4 at the start and at the end, and the cashier is created with a
 * unique suffix and deleted again, so the workspace is the same before and after.
 *
 * The whole scenario runs inside try/finally: a run that breaks in the middle closes the session
 * and the shift it opened, deletes the cashier it created and puts the product back, so a failed
 * run never leaves the workspace in a state that stops the next run from starting.
 */
@Listeners(ExtentReportListener.class)
public class AdminLowStockE2ETest extends BaseTest {

    private static final String ADMIN_EMAIL = "belal.ashor.3249@test.com";
    private static final String ADMIN_PASSWORD = "Belal@2026";
    private static final String CASHIER_PASSWORD = "Test1234";
    private static final String BRANCH = "فرع طنطا - شارع البحر";

    private static final String PRODUCT = "صنف اختبار المخزون";
    private static final String PRODUCT_PRICE = "10";
    private static final String PRODUCT_QUANTITY = "5";
    private static final String PRODUCT_MINIMUM = "4";
    private static final int UNITS_TO_SELL = 2;

    @Test
    public void adminSetupRbacAndLowStockAlert() {

        String suffix = String.valueOf(System.currentTimeMillis() % 1000000);
        String cashierName = "محمود سعيد " + suffix;
        String cashierEmail = "mahmoud.saeed." + suffix + "@test.com";

        LayoutPage layoutPage = new LayoutPage(driver);
        ProductsPage productsPage = new ProductsPage(driver);
        EmployeesPage employeesPage = new EmployeesPage(driver);
        NotificationsPage notificationsPage = new NotificationsPage(driver);
        ShiftsPage shiftsPage = new ShiftsPage(driver);
        SessionsPage sessionsPage = new SessionsPage(driver);

        // Everything this run itself creates, so the finally block removes only that and never an
        // employee, a session, a shift or a value that was already there when the run started.
        boolean cashierCreated = false;
        boolean cashierDeleted = false;
        boolean shiftOpenedHere = false;
        boolean shiftClosed = false;
        boolean sessionOpenedHere = false;
        String sessionUrl = null;
        boolean productTouched = false;
        boolean productRestored = false;

        try {
            step("1. Admin signs in");
            // ---------- 1. Admin signs in ----------
            login(ADMIN_EMAIL, ADMIN_PASSWORD);
            Assert.assertFalse(isLoginErrorShown(), "Login was rejected for " + ADMIN_EMAIL);

            step("2. The product is at 5 in stock with a minimum of 4");
            // ---------- 2. The product is at 5 in stock with a minimum of 4 ----------
            goTo("/products");
            if (productsPage.isProductListed(PRODUCT)) {
                // a previous run left it behind: reuse it instead of piling up a new product
                productsPage.setStockAndMinimum(PRODUCT, PRODUCT_QUANTITY, PRODUCT_MINIMUM);
                waitForToast("تم تعديل المنتج بنجاح");
            } else {
                productsPage.clickAddProduct();
                productsPage.enterName(PRODUCT);
                productsPage.enterPrice(PRODUCT_PRICE);
                productsPage.selectCategory("تسالي");
                productsPage.enterQuantity(PRODUCT_QUANTITY);
                productsPage.enterMinimum(PRODUCT_MINIMUM);
                productsPage.selectUnit("قطعة");
                productsPage.submitProduct();
                waitForToast("تم إضافة المنتج بنجاح");
            }
            productTouched = true;
            Assert.assertTrue(productsPage.isProductListed(PRODUCT),
                    "The product " + PRODUCT + " is not in the products list\n" + productsPage.describeTable());
            Assert.assertFalse(productsPage.isLowStock(PRODUCT),
                    "The product is already flagged as low stock before anything was sold");
            Assert.assertEquals(productsPage.getStockAndMinimum(PRODUCT)[0], PRODUCT_QUANTITY,
                    "The product did not start the run at " + PRODUCT_QUANTITY + " in stock");

            // how many items the low-stock bell already counts, so the alert this run causes can be
            // told apart from one an earlier run left behind
            int bellBefore = notificationsPage.getBellBadgeCount();

            step("3. Create a cashier on the branch");
            // ---------- 3. Create a cashier on the branch ----------
            goTo("/employees");
            employeesPage.clickAddEmployee();
            employeesPage.enterEmployeeName(cashierName);
            employeesPage.enterEmail(cashierEmail);
            employeesPage.enterPassword(CASHIER_PASSWORD);
            selectByVisibleTextOrValue(By.xpath("(//div[@role='dialog']//select)[1]"), "كاشير", "3");
            selectByVisibleTextOrValue(By.xpath("(//div[@role='dialog']//select)[2]"), BRANCH, "4");
            employeesPage.submitEmployeeModal();
            waitForToast("تم إضافة موظف جديد");
            cashierCreated = true;

            step("4. Switch to the new cashier");
            // ---------- 4. Switch to the new cashier ----------
            logout();
            login(cashierEmail, CASHIER_PASSWORD);
            Assert.assertFalse(isLoginErrorShown(),
                    "The new cashier could not sign in with " + cashierEmail);

            step("5. The cashier sells the product");
            // ---------- 5. The cashier sells the product ----------
            goTo("/shifts");
            shiftsPage.clickStartShiftNow();
            shiftsPage.enterOpeningCash("100");
            shiftsPage.confirmStartShift();
            shiftsPage.waitForActiveShift();
            shiftOpenedHere = true;
            Assert.assertTrue(shiftsPage.isShiftActive(), "The cashier could not start a shift");

            goTo("/");
            openSessionOnTable("2", "E2E Stock Guest");
            sessionUrl = driver.getCurrentUrl();
            sessionOpenedHere = sessionUrl.contains("/sessions/");

            for (int i = 0; i < UNITS_TO_SELL; i++) {
                sessionsPage.addItem(PRODUCT);
                waitForToast("تم إضافة الصنف للفاتورة");
            }

            sessionsPage.clickPayAndCloseHeader();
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

            step("6. Back as the admin");
            // ---------- 6. Back as the admin ----------
            logout();
            login(ADMIN_EMAIL, ADMIN_PASSWORD);

            step("7. The product is below its threshold");
            // ---------- 7. The product is below its threshold ----------
            goTo("/products");
            Assert.assertTrue(productsPage.isProductListed(PRODUCT),
                    "The product disappeared from the products list\n" + productsPage.describeTable());
            String rowText = productsPage.getRowText(PRODUCT);
            Assert.assertTrue(productsPage.isLowStock(PRODUCT),
                    "The product is not flagged as low stock after selling " + UNITS_TO_SELL
                            + " units below its minimum. Row text: " + rowText + "\n" + productsPage.describeTable());

            step("8. The stock alert reached the notification bell");
            // ---------- 8. The stock alert reached the notification bell ----------
            // read the badge before the panel is opened: opening it can clear the count
            int bellAfter = notificationsPage.getBellBadgeCount();
            Assert.assertTrue(bellAfter > bellBefore,
                    "The low-stock badge did not grow: it was " + bellBefore + " before the sale and "
                            + bellAfter + " after it");
            notificationsPage.openPanel();
            Assert.assertTrue(notificationsPage.hasAlertContaining(PRODUCT),
                    "No stock notification mentioning " + PRODUCT + " was found in the notification panel");
            notificationsPage.closePanel();

            step("9. Cleanup: the cashier goes, the product goes back to 5");
            // ---------- 9. Cleanup: the cashier goes, the product goes back to 5 ----------
            try {
                goTo("/employees");
                employeesPage.searchEmployee(cashierName);
                employeesPage.clickDeleteEmployee(cashierName);
                employeesPage.confirmDelete();
                cashierDeleted = true;
            } catch (RuntimeException e) {
                System.out.println("[cleanup] could not delete the employee " + cashierName
                        + ": " + e.getMessage());
            }

            try {
                goTo("/products");
                productsPage.setStockAndMinimum(PRODUCT, PRODUCT_QUANTITY, PRODUCT_MINIMUM);
                productRestored = true;
            } catch (RuntimeException e) {
                System.out.println("[cleanup] could not put " + PRODUCT + " back to "
                        + PRODUCT_QUANTITY + ": " + e.getMessage());
            }

            logout();
        } finally {
            cleanUpAfterFailure(sessionOpenedHere, sessionUrl, shiftOpenedHere, shiftClosed,
                    cashierCreated, cashierDeleted, cashierName,
                    productTouched, productRestored,
                    shiftsPage, sessionsPage, productsPage, employeesPage);
        }
    }

    /**
     * Removes what THIS run created, in the order the happy path removes it, so a run that breaks in
     * the middle does not leave an open session, an open shift, a test cashier or a changed product
     * behind. Only things this run created are touched: an employee, a session or a shift that was
     * already there before the run started is left alone. Best effort: a cleanup failure is logged,
     * never thrown, so it cannot hide the real test failure.
     */
    private void cleanUpAfterFailure(boolean sessionOpenedHere, String sessionUrl,
                                     boolean shiftOpenedHere, boolean shiftClosed,
                                     boolean cashierCreated, boolean cashierDeleted, String cashierName,
                                     boolean productTouched, boolean productRestored,
                                     ShiftsPage shiftsPage, SessionsPage sessionsPage,
                                     ProductsPage productsPage, EmployeesPage employeesPage) {
        boolean anythingToClean = sessionOpenedHere
                || (shiftOpenedHere && !shiftClosed)
                || (cashierCreated && !cashierDeleted)
                || (productTouched && !productRestored);
        if (!anythingToClean) {
            return;
        }
        try {
            // Deleting an employee and editing a product need the admin, and a failure can leave
            // the browser signed out or signed in as the cashier this run created.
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
                // only reached when this run started the shift, so any open shift now is this one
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

        if (productTouched && !productRestored) {
            try {
                goTo("/products");
                productsPage.setStockAndMinimum(PRODUCT, PRODUCT_QUANTITY, PRODUCT_MINIMUM);
                System.out.println("[cleanup] put " + PRODUCT + " back to " + PRODUCT_QUANTITY
                        + " / " + PRODUCT_MINIMUM);
            } catch (RuntimeException e) {
                System.out.println("[cleanup] could not put " + PRODUCT + " back to "
                        + PRODUCT_QUANTITY + " / " + PRODUCT_MINIMUM + ": " + e);
            }
        }
    }
}
