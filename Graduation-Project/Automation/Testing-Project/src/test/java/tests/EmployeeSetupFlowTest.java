package tests;

import listeners.ExtentReportListener;
import org.openqa.selenium.By;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.WebDriverWait;
import org.testng.annotations.Listeners;
import org.testng.annotations.Test;
import pages.BranchesPage;
import pages.EmployeesPage;
import pages.LayoutPage;
import pages.LoginPage;
import pages.RolesPage;

import java.time.Duration;

/**
 * Team flow 1 - a new branch, a new role and the employee who gets them, then the cleanup.
 *
 * This is the team's original first flow: the admin adds a branch, a role and an employee, then
 * searches and deletes the employee, the role and the branch in that order (the app refuses to
 * delete a branch or a role that an employee still points at).
 *
 * It runs on the shared demo workspace the flow was written against. Everything it creates is
 * named by the flow itself and removed by it, in the happy path and in the finally block, so a
 * failed run never leaves an employee, a role or a branch behind.
 */
@Listeners(ExtentReportListener.class)
public class EmployeeSetupFlowTest extends BaseTest {

    private static final String ADMIN_EMAIL = "admin@test.com";
    private static final String ADMIN_PASSWORD = "password";

    private static final String BRANCH_NAME = "Auto Branch";
    private static final String ROLE_NAME = "Auto Role";
    private static final String EMPLOYEE_NAME = "Auto Name";

    @Test
    public void adminCreatesBranchRoleAndEmployee() {
        LoginPage loginPage = new LoginPage(driver);
        LayoutPage layoutPage = new LayoutPage(driver);
        BranchesPage branchesPage = new BranchesPage(driver);
        RolesPage rolesPage = new RolesPage(driver);
        EmployeesPage employeesPage = new EmployeesPage(driver);

        // what this run itself creates and removes, so the finally block touches only that
        boolean branchCreated = false;
        boolean roleCreated = false;
        boolean employeeCreated = false;
        boolean employeeDeleted = false;
        boolean roleDeleted = false;
        boolean branchDeleted = false;

        try {
            step("1. Admin signs in");
            login(ADMIN_EMAIL, ADMIN_PASSWORD);

            step("2. Add a branch");
            layoutPage.goToBranches();
            branchesPage.clickAddBranch();
            branchesPage.enterBranchName(BRANCH_NAME);
            branchesPage.enterSessionFee("50");
            branchesPage.enterAddress("Test ST.");
            branchesPage.submitBranchModal();
            branchCreated = true;

            step("3. Add a role with the permissions it needs");
            layoutPage.goToRoles();
            rolesPage.clickAddRole();
            rolesPage.enterRoleName(ROLE_NAME);
            rolesPage.toggleWholeGroup("لوحة التحكم");
            rolesPage.togglePermission("عرض الفروع");
            rolesPage.togglePermission("إضافة فروع");
            rolesPage.submitRoleModal();
            roleCreated = true;

            step("4. Add an employee on that role and branch");
            layoutPage.goToEmployees();
            employeesPage.clickAddEmployee();
            employeesPage.enterEmployeeName(EMPLOYEE_NAME);
            employeesPage.enterEmail("auto@test.com");
            employeesPage.enterPassword("f6876#$4689t@");
            employeesPage.selectRole(ROLE_NAME);
            employeesPage.selectBranch(BRANCH_NAME);
            employeesPage.submitEmployeeModal();
            employeeCreated = true;

            step("5. Search and delete the employee");
            layoutPage.goToEmployees();
            employeesPage.searchEmployee(EMPLOYEE_NAME);
            employeesPage.clickDeleteEmployee(EMPLOYEE_NAME);
            employeesPage.confirmDelete();
            employeeDeleted = true;

            step("6. Search and delete the role");
            layoutPage.goToRoles();
            rolesPage.searchRole(ROLE_NAME);
            rolesPage.clickDeleteRole(ROLE_NAME);
            rolesPage.confirmDelete();
            roleDeleted = true;

            step("7. Search and delete the branch");
            layoutPage.goToBranches();
            branchesPage.searchBranch(BRANCH_NAME);
            branchesPage.clickDeleteBranch(BRANCH_NAME);
            branchesPage.confirmDelete();
            branchDeleted = true;

            step("8. Logout");
            layoutPage.logout();
        } finally {
            cleanUp(employeeCreated, employeeDeleted, roleCreated, roleDeleted,
                    branchCreated, branchDeleted, loginPage, layoutPage,
                    employeesPage, rolesPage, branchesPage);
        }
    }

    /**
     * Removes the branch, role and employee this run created, in that order (employee first: it
     * refers to the role and the branch), and only the ones this run created and that are still
     * there. Best effort: a failure is logged and never replaces the real test failure.
     */
    private void cleanUp(boolean employeeCreated, boolean employeeDeleted,
                         boolean roleCreated, boolean roleDeleted,
                         boolean branchCreated, boolean branchDeleted,
                         LoginPage loginPage, LayoutPage layoutPage,
                         EmployeesPage employeesPage, RolesPage rolesPage,
                         BranchesPage branchesPage) {
        boolean employeeLeft = employeeCreated && !employeeDeleted;
        boolean roleLeft = roleCreated && !roleDeleted;
        boolean branchLeft = branchCreated && !branchDeleted;
        if (!employeeLeft && !roleLeft && !branchLeft) {
            return;
        }
        signInIfNeeded(loginPage, ADMIN_EMAIL, ADMIN_PASSWORD);

        if (employeeLeft) {
            try {
                layoutPage.goToEmployees();
                employeesPage.searchEmployee(EMPLOYEE_NAME);
                employeesPage.clickDeleteEmployee(EMPLOYEE_NAME);
                employeesPage.confirmDelete();
                System.out.println("[cleanup] deleted the employee this run created: " + EMPLOYEE_NAME);
            } catch (RuntimeException e) {
                System.out.println("[cleanup] could not delete the employee " + EMPLOYEE_NAME + ": " + e);
            }
        }
        if (roleLeft) {
            try {
                layoutPage.goToRoles();
                rolesPage.searchRole(ROLE_NAME);
                rolesPage.clickDeleteRole(ROLE_NAME);
                rolesPage.confirmDelete();
                System.out.println("[cleanup] deleted the role this run created: " + ROLE_NAME);
            } catch (RuntimeException e) {
                System.out.println("[cleanup] could not delete the role " + ROLE_NAME + ": " + e);
            }
        }
        if (branchLeft) {
            try {
                layoutPage.goToBranches();
                branchesPage.searchBranch(BRANCH_NAME);
                branchesPage.clickDeleteBranch(BRANCH_NAME);
                branchesPage.confirmDelete();
                System.out.println("[cleanup] deleted the branch this run created: " + BRANCH_NAME);
            } catch (RuntimeException e) {
                System.out.println("[cleanup] could not delete the branch " + BRANCH_NAME + ": " + e);
            }
        }
    }

    /**
     * The happy path ends with a logout, so a failure can leave the browser on the login page.
     * Drives the login form from a cleared session, which is the one state that is always the same.
     */
    private void signInIfNeeded(LoginPage loginPage, String email, String password) {
        try {
            try {
                ((org.openqa.selenium.JavascriptExecutor) driver).executeScript("window.localStorage.clear();");
            } catch (RuntimeException ignored) {
                // not on the app's origin yet; the navigation below fixes that
            }
            driver.get(BASE_URL + "/login");
            new WebDriverWait(driver, Duration.ofSeconds(20)).until(
                    ExpectedConditions.visibilityOfElementLocated(By.cssSelector("form input[type='email']")));
            loginPage.enterEmail(email);
            loginPage.enterPassword(password);
            loginPage.clickLogin();
            new WebDriverWait(driver, Duration.ofSeconds(20)).until(d -> !d.getCurrentUrl().contains("/login"));
        } catch (RuntimeException e) {
            System.out.println("[cleanup] could not sign back in as " + email + ": " + e);
        }
    }
}
