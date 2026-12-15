package pages;

import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.FindBy;


public class LayoutPage extends BasePage {

    WebDriver driver;
    public LayoutPage(WebDriver driver) {
        super(driver);
        this.driver = driver;
    }

    // ---------- Main ----------
    @FindBy(css = "aside a[href='/']") WebElement dashboardLink;
    @FindBy(css = "aside a[href='/sessions']") WebElement sessionsLink;
    @FindBy(css = "aside a[href='/invoices']") WebElement invoicesLink;
    @FindBy(css = "aside a[href='/customers']") WebElement customersLink;

    // ---------- Management ----------
    @FindBy(css = "aside a[href='/products']") WebElement productsLink;
    @FindBy(css = "aside a[href='/shifts']") WebElement shiftsLink;
    @FindBy(css = "aside a[href='/branches']") WebElement branchesLink;
    @FindBy(css = "aside a[href='/employees']") WebElement employeesLink;
    @FindBy(css = "aside a[href='/roles']") WebElement rolesLink;

    // ---------- System ----------
    @FindBy(css = "aside a[href='/reports']") WebElement reportsLink;
    @FindBy(css = "aside a[href='/settings']") WebElement settingsLink;
    @FindBy(css = "aside a[href='/activity-log']") WebElement activityLogLink;

    // ---------- Controls, user block, footer ----------
    @FindBy(css = "aside button[title='تصغير']") WebElement collapseButton;
    @FindBy(xpath = "//aside//button[contains(.,'تسجيل الخروج')]") WebElement logoutButton; // XPath: no attribute to use
    @FindBy(css = "aside a[href*='moustafagebreel.online']") WebElement developerLink;

    // ---------- Header (top bar) ----------
    @FindBy(css = "header button[class*='md:flex'][class*='flex-1']") WebElement quickSearchButton;  // "بحث سريع... Ctrl K"
    @FindBy(css = "header button[title='يجب بدء وردية لفتح جلسات']") WebElement startShiftButton;   // "ابدأ وردية"
    @FindBy(xpath = "//header//button[contains(.,'كل الفروع')]") WebElement branchSelectorButton;    // XPath: text only

    // ---------- Header: who is signed in, and the branch that user is scoped to ----------
    // The owner gets a button that says "كل الفروع"; an employee tied to one branch gets a static
    // badge carrying that branch's name instead, so the two are read differently.
    @FindBy(xpath = "//header//div[contains(@class,'border-s')][.//div[contains(@class,'rounded-full')]]//span[contains(@class,'font-semibold')]") WebElement headerUserName;
    @FindBy(xpath = "//header//div[contains(@class,'border-s')][.//div[contains(@class,'rounded-full')]]//span[contains(@class,'rounded-md')]") WebElement headerUserRole;
    @FindBy(xpath = "//header//span[contains(@class,'bg-primary-50')]//span[contains(@class,'truncate')]") WebElement headerBranchBadge;
    @FindBy(css = "header button[aria-label='الوضع الليلي']") WebElement nightModeButton;
    @FindBy(css = "header button[aria-label='الإشعارات']") WebElement notificationsButton;

    /** The page's normal wait, the same 10 s BasePage uses. */
    private org.openqa.selenium.support.ui.WebDriverWait waitFor(long seconds) {
        return new org.openqa.selenium.support.ui.WebDriverWait(driver, java.time.Duration.ofSeconds(seconds));
    }

    // ================= Navigation =================
    public void goToDashboard() { click(dashboardLink); }
    public void goToSessions() { click(sessionsLink); }
    public void goToInvoices() { click(invoicesLink); }
    public void goToCustomers() { click(customersLink); }
    public void goToProducts() { click(productsLink); }
    public void goToShifts() { click(shiftsLink); }
    public void goToBranches() { click(branchesLink); }
    public void goToEmployees() { click(employeesLink); }
    public void goToRoles() { click(rolesLink); }
    public void goToReports() { click(reportsLink); }
    public void goToSettings() { click(settingsLink); }
    public void goToActivityLog() { click(activityLogLink); }

    // ================= Other actions =================
    public void collapseMenu() { click(collapseButton); }
    public void clickDeveloperLink() { click(developerLink); }
    public void logout() { click(logoutButton); }

    // ================= Header (top bar) =================
    public void clickQuickSearch() { click(quickSearchButton); }
    public void clickStartShift() { click(startShiftButton); }
    public void clickBranchSelector() { click(branchSelectorButton); }
    public void clickNightMode() { click(nightModeButton); }
    public void clickNotifications() { click(notificationsButton); }

    // ================= Header: the signed-in user and their branch =================
    public String getHeaderUserName() {
        waitFor(20).until(org.openqa.selenium.support.ui.ExpectedConditions.visibilityOf(headerUserName));
        return headerUserName.getText().trim();
    }

    public String getHeaderUserRole() {
        waitFor(20).until(org.openqa.selenium.support.ui.ExpectedConditions.visibilityOf(headerUserRole));
        return headerUserRole.getText().trim();
    }

    /** The branch badge in the header, shown to an employee who is tied to one branch. */
    public String getHeaderBranchBadge() {
        waitFor(20).until(org.openqa.selenium.support.ui.ExpectedConditions.visibilityOf(headerBranchBadge));
        return headerBranchBadge.getText().trim();
    }

    /** True while the header shows the owner's "كل الفروع" button instead of one branch. */
    public boolean isAllBranchesShown() {
        return !driver.findElements(By.xpath("//header//button[contains(.,'كل الفروع')]")).isEmpty();
    }

    /**
     * True when the floor map offers this branch in its branch picker. That picker is filled from the
     * branches the signed-in user may work on, so it is a second look at the same question from the
     * cashier's own session, next to the header badge.
     */
    public boolean isBranchOfferedInFloorMap(String branchName) {
        // the floor map fills its branch picker from a request after the page paints, so a one-shot
        // look straight after driver.get() finds nothing and the check has to wait for it
        By picker = By.xpath("//main//select[.//option[normalize-space()='" + branchName + "']]");
        long deadline = System.currentTimeMillis() + 10_000;
        do {
            if (!driver.findElements(picker).isEmpty()) {
                return true;
            }
            try { Thread.sleep(200); } catch (InterruptedException e) { Thread.currentThread().interrupt(); }
        } while (System.currentTimeMillis() < deadline);
        return false;
    }

}
