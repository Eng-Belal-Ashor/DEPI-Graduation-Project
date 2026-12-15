package tests;

import org.testng.Assert;
import listeners.ExtentReportListener;
import org.testng.annotations.Listeners;
import org.testng.annotations.Test;
import pages.BranchesPage;
import pages.EmployeesPage;
import pages.LayoutPage;

/**
 * Scenario 3 - A new branch, and the cashier who is tied to it.
 *
 * owner adds a branch with a session price -> adds a cashier on that branch -> signs out ->
 * signs in as that cashier -> the branch is there for the cashier in their own session, in the
 * header badge and in the floor map's branch picker.
 *
 * The point of the scenario is the last step: it does not stop at "the login worked", it checks the
 * branch the owner created is really visible to the employee the owner put on it.
 *
 * Both records are named with the run tag, so a run never collides with what an earlier run left
 * behind, and the whole scenario runs inside try/finally: a run that breaks in the middle still
 * removes the cashier it created and then the branch, in that order, because the app refuses to
 * delete a branch while an employee is still on it.
 */
@Listeners(ExtentReportListener.class)
public class NewBranchCashierE2ETest extends BaseTest {

    private static final String ADMIN_EMAIL = "cash@test.com";
    private static final String ADMIN_PASSWORD = "testtest";
    private static final String CASHIER_PASSWORD = "Test1234";

    // the session price the branch is created with, and the role the employee dialog offers.
    // The role list is per workspace ("cashier" here, plus a custom Arabic "كاشير" in another one),
    // and the tables print the role in Arabic, so the choice is "cashier" and the checks accept both.
    private static final String SESSION_PRICE = "45";
    private static final String CASHIER_ROLE = "cashier";
    private static final String CASHIER_ROLE_LABEL = "كاشير";

    @Test
    public void newBranchAndCashierCanSeeIt() {

        String tag = String.valueOf(System.currentTimeMillis() % 1000000);
        String branchName = "فرع اختبار " + tag;
        String cashierName = "كاشير اختبار " + tag;
        String cashierEmail = "cashier." + tag + "@test.com";

        LayoutPage layoutPage = new LayoutPage(driver);
        BranchesPage branchesPage = new BranchesPage(driver);
        EmployeesPage employeesPage = new EmployeesPage(driver);

        // Everything this run itself creates, so the finally block removes only that and never a
        // branch or an employee that was already there when the run started.
        boolean branchCreated = false;
        boolean branchDeleted = false;
        boolean cashierCreated = false;
        boolean cashierDeleted = false;

        try {
            step("1. Login as the owner");
            // ---------- 1. Login as the owner ----------
            login(ADMIN_EMAIL, ADMIN_PASSWORD);
            Assert.assertFalse(isLoginErrorShown(), "Login was rejected for " + ADMIN_EMAIL);

            step("2. Add a branch with a session price");
            // ---------- 2. Add a branch with a session price ----------
            goTo("/branches");
            branchesPage.clickAddBranch();
            branchesPage.enterBranchName(branchName);
            branchesPage.enterSessionFee(SESSION_PRICE);
            branchesPage.submitBranchModal();
            waitForToast("تم إضافة الفرع بنجاح");
            branchCreated = true;

            Assert.assertTrue(branchesPage.isBranchListed(branchName),
                    "The branch " + branchName + " is not in the branches list after adding it");
            String feeCell = branchesPage.getBranchSessionFee(branchName);
            Assert.assertTrue(feeCell.contains(SESSION_PRICE),
                    "The new branch does not show the session price " + SESSION_PRICE
                            + ". Its fee cell reads: " + feeCell);

            step("3. Add a cashier on that branch");
            // ---------- 3. Add a cashier on that branch ----------
            goTo("/employees");
            employeesPage.clickAddEmployee();
            employeesPage.enterEmployeeName(cashierName);
            employeesPage.enterEmail(cashierEmail);
            employeesPage.enterPassword(CASHIER_PASSWORD);
            employeesPage.selectRole(CASHIER_ROLE);
            employeesPage.selectBranch(branchName);
            employeesPage.submitEmployeeModal();
            waitForToast("تم إضافة موظف جديد");
            cashierCreated = true;

            Assert.assertTrue(employeesPage.isEmployeeListed(cashierName),
                    "The cashier " + cashierName + " is not in the employees list after adding them");

            // the list paints the new row from the response and only fills its branch column on the
            // next load, so the page is opened again before the branch scope is read
            goTo("/employees");
            Assert.assertTrue(employeesPage.isEmployeeListed(cashierName),
                    "The cashier " + cashierName + " disappeared from the employees list");
            assertIsCashierRole(employeesPage.getEmployeeRole(cashierName), "role column of the employees list");
            String branchCell = employeesPage.getEmployeeBranch(cashierName);
            Assert.assertTrue(branchCell.contains(branchName),
                    "The cashier is not tied to " + branchName + ". The branch column reads: " + branchCell);

            step("4. Logout");
            // ---------- 4. Logout ----------
            logout();

            step("5. Login as the new cashier");
            // ---------- 5. Login as the new cashier ----------
            login(cashierEmail, CASHIER_PASSWORD);
            Assert.assertFalse(isLoginErrorShown(),
                    "The new cashier could not sign in with " + cashierEmail);

            step("6. The branch is there for the cashier, in the cashier's own view");
            // ---------- 6. The branch is there for the cashier, in the cashier's own view ----------
            // Not "the login worked": the header has to say who this is and which branch they are
            // tied to, and the floor map has to offer that branch to them.
            Assert.assertEquals(layoutPage.getHeaderUserName(), cashierName,
                    "The header does not show the cashier who signed in");
            assertIsCashierRole(layoutPage.getHeaderUserRole(), "role in the header");
            Assert.assertFalse(layoutPage.isAllBranchesShown(),
                    "The header still offers every branch, so the cashier is not scoped to one branch");
            Assert.assertEquals(layoutPage.getHeaderBranchBadge(), branchName,
                    "The header branch badge does not show the branch the owner created");

            goTo("/");
            Assert.assertTrue(layoutPage.isBranchOfferedInFloorMap(branchName),
                    "The cashier's floor map does not offer the branch " + branchName);

            step("7. Cleanup: the cashier goes, then the branch");
            // ---------- 7. Cleanup: the cashier goes, then the branch ----------
            // The cashier's logout does not land on /login the way the owner's does: it drops the
            // token and shows the public landing page at "/", so the shared logout() helper, which
            // waits for /login, never returns for a cashier. The session is ended the same way the app
            // ends it here: the token in localStorage goes, then the login page is opened.
            clearLocalStorage();
            goTo("/login");
            login(ADMIN_EMAIL, ADMIN_PASSWORD);

            // the employee goes first: the app will not delete a branch an employee is still on
            try {
                goTo("/employees");
                employeesPage.searchEmployee(cashierName);
                employeesPage.clickDeleteEmployee(cashierName);
                employeesPage.confirmDelete();
                waitForToast("تم حذف الموظف");
                cashierDeleted = true;
            } catch (RuntimeException e) {
                System.out.println("[cleanup] could not delete the cashier " + cashierName + ": " + e);
            }

            try {
                goTo("/branches");
                branchesPage.clickDeleteBranch(branchName);
                branchesPage.confirmDelete();
                waitForToast("تم حذف الفرع بنجاح");
                branchDeleted = true;
            } catch (RuntimeException e) {
                System.out.println("[cleanup] could not delete the branch " + branchName + ": " + e);
            }

            Assert.assertTrue(cashierDeleted, "The cashier this run created was not deleted");
            Assert.assertTrue(branchDeleted, "The branch this run created was not deleted");
            Assert.assertFalse(branchesPage.isBranchListed(branchName),
                    "The branch " + branchName + " is still in the branches list after deleting it");

            step("8. Logout");
            // ---------- 8. Logout ----------
            logout();
        } finally {
            cleanUpAfterFailure(cashierCreated, cashierDeleted, cashierName,
                    branchCreated, branchDeleted, branchName,
                    branchesPage, employeesPage);
        }
    }

    /**
     * The app prints a role in the workspace's own words, so the cashier role is accepted as either
     * the option text the dialog offered or the Arabic label the tables show.
     */
    private static void assertIsCashierRole(String shown, String where) {
        Assert.assertTrue(shown.contains(CASHIER_ROLE_LABEL) || shown.toLowerCase().contains(CASHIER_ROLE),
                "The " + where + " does not show the cashier role. It reads: " + shown);
    }

    /**
     * Removes what THIS run created, in the order the happy path removes it, so a run that breaks in
     * the middle does not leave a test cashier or a test branch behind. Only things this run created
     * are touched. Best effort: a cleanup failure is logged, never thrown, so it cannot hide the real
     * test failure.
     */
    private void cleanUpAfterFailure(boolean cashierCreated, boolean cashierDeleted, String cashierName,
                                     boolean branchCreated, boolean branchDeleted, String branchName,
                                     BranchesPage branchesPage, EmployeesPage employeesPage) {
        boolean anythingToClean = (cashierCreated && !cashierDeleted)
                || (branchCreated && !branchDeleted);
        if (!anythingToClean) {
            return;
        }
        try {
            // deleting needs the owner, and a failure can leave the browser signed in as the cashier
            clearLocalStorage();
            login(ADMIN_EMAIL, ADMIN_PASSWORD);
        } catch (RuntimeException e) {
            System.out.println("[cleanup] could not sign back in as the owner: " + e);
            return;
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

        if (branchCreated && !branchDeleted) {
            try {
                goTo("/branches");
                branchesPage.clickDeleteBranch(branchName);
                branchesPage.confirmDelete();
                System.out.println("[cleanup] deleted the branch this run created: " + branchName);
            } catch (RuntimeException e) {
                System.out.println("[cleanup] could not delete the branch this run created ("
                        + branchName + "): " + e);
            }
        }
    }
}
