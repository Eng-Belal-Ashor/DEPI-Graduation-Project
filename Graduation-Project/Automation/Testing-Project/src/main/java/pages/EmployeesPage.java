package pages;

import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.FindBy;
import org.openqa.selenium.support.ui.Select;

import java.util.ArrayList;
import java.util.List;


public class EmployeesPage extends BasePage {

    WebDriver driver;
    public EmployeesPage(WebDriver driver) {
        super(driver);
        this.driver = driver;
    }

    // ---------- Header and search ----------
    @FindBy(xpath = "//main//button[contains(@class,'fi-btn-primary')]") WebElement addEmployeeButton;
    @FindBy(xpath = "//main//input[contains(@class,'fi-search-input')]") WebElement searchInput;

    // ---------- Pagination ----------
    @FindBy(xpath = "//main//button[@aria-label='الصفحة السابقة']") WebElement previousPageButton;
    @FindBy(xpath = "//main//button[@aria-label='الصفحة التالية']") WebElement nextPageButton;

    // ---------- Add / edit modal ----------
    @FindBy(xpath = "//div[@role='dialog']//input[contains(@class,'fi-input') and not(@type)]") WebElement employeeNameInput;
    @FindBy(xpath = "//div[@role='dialog']//input[@type='email']") WebElement emailInput;
    @FindBy(xpath = "//div[@role='dialog']//input[@type='password']") WebElement passwordInput;
    @FindBy(xpath = "(//div[@role='dialog']//select)[1]") WebElement roleSelect;
    @FindBy(xpath = "(//div[@role='dialog']//select)[2]") WebElement branchSelect;
    @FindBy(xpath = "//div[@role='dialog']//button[contains(@class,'fi-btn-primary')]") WebElement submitModalButton;
    @FindBy(xpath = "//div[@role='dialog']//button[contains(@class,'fi-btn-secondary')]") WebElement cancelModalButton;
    @FindBy(xpath = "//div[@role='dialog']//button[@aria-label='إغلاق']") WebElement closeModalButton;

    // ---------- Delete confirmation modal ----------
    @FindBy(xpath = "//div[@role='dialog']//button[contains(@class,'fi-btn-danger')]") WebElement confirmDeleteButton;

    /** Waits for a field of the open dialog to be on screen, the same 10 s BasePage uses. */
    private void waitFor(WebElement element) {
        new org.openqa.selenium.support.ui.WebDriverWait(driver, java.time.Duration.ofSeconds(10))
                .until(org.openqa.selenium.support.ui.ExpectedConditions.visibilityOf(element));
    }

    // ================= Header and search =================
    public void clickAddEmployee() { click(addEmployeeButton); }
    public void searchEmployee(String text) { type(searchInput, text); }

    // ================= Row actions (by employee name) =================
    // The table is filled after the page paints, so the row is waited for before its buttons are
    // looked up: a one-shot findElement right after driver.get() misses it every time.
    public void clickEditEmployee(String employeeName) {
        click(row(employeeName).findElement(By.xpath(".//button[@title='تعديل']")));
    }
    public void clickDeleteEmployee(String employeeName) {
        click(row(employeeName).findElement(By.xpath(".//button[@title='حذف']")));
    }

    private WebElement row(String employeeName) {
        WebElement row = waitForRow(employeeRow(employeeName));
        if (row == null) {
            throw new java.util.NoSuchElementException("The employee " + employeeName
                    + " never showed up in the employees table within " + ROW_WAIT_SECONDS + " s");
        }
        return row;
    }

    // ================= Pagination =================
    public void clickNextPage() { click(nextPageButton); }
    public void clickPreviousPage() { click(previousPageButton); }
    public void goToPage(int pageNumber) {
        click(driver.findElement(By.xpath("//main//div[contains(@class,'fi-card-header')]//button[normalize-space()='" + pageNumber + "']")));
    }

    // ================= Add / edit modal =================
    public void enterEmployeeName(String name) { type(employeeNameInput, name); }
    public void enterEmail(String email) { type(emailInput, email); }
    public void enterPassword(String password) { type(passwordInput, password); }
    /**
     * Picks a role however that workspace spells it. The role list is not the same everywhere: one
     * workspace offers "admin" / "cashier" / "Security", another adds a custom Arabic "كاشير", and the
     * employees table then prints the role in Arabic while the option text is English. So the exact
     * text is tried first, then the option value, then any option whose text carries the word.
     */
    public void selectRole(String role) {
        // the dialog has just opened, so the field is waited for before the Select is built on it
        waitFor(roleSelect);
        Select select = new Select(roleSelect);
        List<WebElement> options = select.getOptions();
        List<String> seen = new ArrayList<>();

        for (WebElement option : options) {
            String text = option.getText().trim();
            if (text.isEmpty()) {
                continue;
            }
            seen.add(text);
            if (text.equals(role)) {
                select.selectByVisibleText(option.getText());
                return;
            }
        }
        for (WebElement option : options) {
            String value = option.getAttribute("value");
            if (value != null && value.equalsIgnoreCase(role)) {
                select.selectByValue(value);
                return;
            }
        }
        for (WebElement option : options) {
            String text = option.getText().trim();
            if (!text.isEmpty() && text.toLowerCase().contains(role.toLowerCase())) {
                select.selectByVisibleText(option.getText());
                return;
            }
        }
        throw new org.openqa.selenium.NoSuchElementException(
                "The role '" + role + "' is not offered in the add-employee dialog. Roles offered: " + seen);
    }

    public void selectBranch(String branch) {
        waitFor(branchSelect);
        new Select(branchSelect).selectByVisibleText(branch);
    }
    public void submitEmployeeModal() { click(submitModalButton); }
    public void cancelModal() { click(cancelModalButton); }
    public void closeModal() { click(closeModalButton); }

    // ================= Delete confirmation =================
    public void confirmDelete() { click(confirmDeleteButton); }

    // ================= Row lookup =================
    private static final long ROW_WAIT_SECONDS = 10;

    private String employeeRow(String employeeName) {
        return "//main//table//tbody//tr[.//p[normalize-space()='" + employeeName + "']]";
    }

    /** True when the employee's own row has really rendered; a genuine timeout returns false. */
    public boolean isEmployeeListed(String employeeName) {
        return waitForRow(employeeRow(employeeName)) != null;
    }

    /** The branch scope the list shows for one employee ("نطاق الفرع"). */
    public String getEmployeeBranch(String employeeName) {
        return cell(employeeName, 3);
    }

    /** The role the list shows for one employee ("الدور والصلاحية"). */
    public String getEmployeeRole(String employeeName) {
        return cell(employeeName, 2);
    }

    private String cell(String employeeName, int cellNumber) {
        WebElement row = waitForRow(employeeRow(employeeName));
        if (row == null) {
            throw new java.util.NoSuchElementException("The employee " + employeeName
                    + " never showed up in the employees table within " + ROW_WAIT_SECONDS + " s");
        }
        return row.findElement(By.xpath("./td[" + cellNumber + "]")).getText().trim();
    }

    /** Polls for a row until it appears and carries text, so a skeleton row can never stand in for it. */
    private WebElement waitForRow(String rowXpath) {
        long deadline = System.currentTimeMillis() + ROW_WAIT_SECONDS * 1000L;
        do {
            for (WebElement row : driver.findElements(By.xpath(rowXpath))) {
                String text = row.getText();
                if (text != null && !text.trim().isEmpty()) {
                    return row;
                }
            }
            try { Thread.sleep(200); } catch (InterruptedException e) { Thread.currentThread().interrupt(); }
        } while (System.currentTimeMillis() < deadline);
        return null;
    }
}
