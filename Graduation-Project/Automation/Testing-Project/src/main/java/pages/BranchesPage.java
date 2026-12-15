package pages;

import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.FindBy;
import org.openqa.selenium.support.ui.Select;


public class BranchesPage extends BasePage {

    WebDriver driver;
    public BranchesPage(WebDriver driver) {
        super(driver);
        this.driver = driver;
    }

    // ---------- Header and search ----------
    @FindBy(xpath = "//main//button[contains(@class,'fi-btn-primary')]") WebElement addBranchButton;
    @FindBy(xpath = "//main//input[contains(@class,'fi-search-input')]") WebElement searchInput;

    // ---------- Add / edit branch modal (same fields in both) ----------
    @FindBy(xpath = "//div[@role='dialog']//input[contains(@class,'fi-input') and not(@type)]") WebElement branchNameInput;
    @FindBy(xpath = "//div[@role='dialog']//input[@type='number']") WebElement sessionFeeInput;
    @FindBy(xpath = "//div[@role='dialog']//textarea") WebElement addressInput;
    @FindBy(xpath = "//div[@role='dialog']//button[contains(@class,'fi-btn-primary')]") WebElement submitModalButton;
    @FindBy(xpath = "//div[@role='dialog']//button[contains(@class,'fi-btn-secondary')]") WebElement cancelModalButton;
    @FindBy(xpath = "//div[@role='dialog']//button[@aria-label='إغلاق']") WebElement closeModalButton;

    // ---------- Delete confirmation modal ----------
    @FindBy(xpath = "//div[@role='dialog']//button[contains(@class,'fi-btn-danger')]") WebElement confirmDeleteButton;

    // ---------- Room management modal: zones ----------
    @FindBy(xpath = "//div[@role='dialog']//input[starts-with(@placeholder,'اسم المنطقة')]") WebElement zoneNameInput;
    @FindBy(xpath = "//div[@role='dialog']//button[@type='submit'][normalize-space()='إضافة منطقة']") WebElement addZoneButton;

    // ---------- Room management modal: add table ----------
    @FindBy(xpath = "//div[@role='dialog']//input[starts-with(@placeholder,'مثال: طاولة')]") WebElement tableNameInput;
    @FindBy(xpath = "//div[@role='dialog']//select") WebElement tableZoneSelect;
    @FindBy(xpath = "//div[@role='dialog']//input[@type='number']") WebElement tableCapacityInput;
    @FindBy(xpath = "//div[@role='dialog']//button[@type='submit'][contains(normalize-space(),'إضافة طاولة')]") WebElement addTableButton;

    // ================= Header and search =================
    public void clickAddBranch() { click(addBranchButton); }
    public void searchBranch(String text) { type(searchInput, text); }

    // ================= Branch row actions (by branch name) =================
    // The table is filled after the page paints, so the row is waited for before its buttons are
    // looked up: a one-shot findElement right after driver.get() misses it every time.
    public void clickEditBranch(String branchName) {
        click(row(branchName).findElement(By.xpath(".//button[@title='تعديل']")));
    }
    public void clickDeleteBranch(String branchName) {
        click(row(branchName).findElement(By.xpath(".//button[@title='حذف']")));
    }
    public void clickManageRooms(String branchName) {
        click(row(branchName).findElement(By.xpath("./td[3]//button")));
    }

    private WebElement row(String branchName) {
        WebElement row = waitForRow(branchRow(branchName));
        if (row == null) {
            throw new java.util.NoSuchElementException("The branch " + branchName
                    + " never showed up in the branches table within " + ROW_WAIT_SECONDS + " s");
        }
        return row;
    }

    // ================= Add / edit branch modal =================
    public void enterBranchName(String name) { type(branchNameInput, name); }
    public void enterSessionFee(String fee) { type(sessionFeeInput, fee); }
    public void enterAddress(String address) { type(addressInput, address); }
    public void submitBranchModal() { click(submitModalButton); }
    public void cancelModal() { click(cancelModalButton); }
    public void closeModal() { click(closeModalButton); }

    // ================= Delete confirmation =================
    public void confirmDelete() { click(confirmDeleteButton); }

    // ================= Table =================
    /** True when the branch's own row has really rendered; a genuine timeout returns false. */
    public boolean isBranchListed(String branchName) {
        return waitForRow(branchRow(branchName)) != null;
    }

    /** The session price the list shows for one branch ("تعريفة الجلسة"), e.g. "45 ج.م". */
    public String getBranchSessionFee(String branchName) {
        return cell(branchName, 2);
    }

    /** The address the list shows under the branch name. */
    public String getBranchAddress(String branchName) {
        return cell(branchName, 1);
    }

    // ================= Room management modal: zones =================
    public void enterZoneName(String name) { type(zoneNameInput, name); }
    public void clickAddZone() { click(addZoneButton); }

    // ================= Room management modal: add table =================
    public void enterTableName(String name) { type(tableNameInput, name); }
    public void selectTableZone(String zoneName) { new Select(tableZoneSelect).selectByVisibleText(zoneName); }
    public void enterTableCapacity(String capacity) { type(tableCapacityInput, capacity); }
    public void clickAddTable() { click(addTableButton); }

    // ================= Room management modal: table cards (by table name) =================
    private String card(String tableName) {
        return "//div[@role='dialog']//div[contains(@class,'grid')]/div[.//span[normalize-space()='" + tableName + "']]";
    }
    public void clickEditTable(String tableName) {
        click(driver.findElement(By.xpath(card(tableName) + "//button[@title='تعديل']")));
    }
    public void clickDeleteTable(String tableName) {
        click(driver.findElement(By.xpath(card(tableName) + "//button[@title='حذف']")));
    }

    // ================= Room management modal: inline table edit =================
    public void editTableName(String tableName, String newName) {
        type(driver.findElement(By.xpath(card(tableName) + "//input[@type='text']")), newName);
    }
    public void editTableZone(String tableName, String zoneName) {
        new Select(driver.findElement(By.xpath(card(tableName) + "//select"))).selectByVisibleText(zoneName);
    }
    public void editTableCapacity(String tableName, String capacity) {
        type(driver.findElement(By.xpath(card(tableName) + "//input[@type='number']")), capacity);
    }
    public void saveTableEdit(String tableName) {
        click(driver.findElement(By.xpath(card(tableName) + "//button[@type='submit'][normalize-space()='حفظ']")));
    }
    public void cancelTableEdit(String tableName) {
        click(driver.findElement(By.xpath(card(tableName) + "//button[normalize-space()='إلغاء']")));
    }

    // ================= Row lookup =================
    private static final long ROW_WAIT_SECONDS = 10;

    private String branchRow(String branchName) {
        return "//main//table//tbody//tr[.//p[normalize-space()='" + branchName + "']]";
    }

    private String cell(String branchName, int cellNumber) {
        WebElement row = waitForRow(branchRow(branchName));
        if (row == null) {
            throw new java.util.NoSuchElementException("The branch " + branchName
                    + " never showed up in the branches table within " + ROW_WAIT_SECONDS + " s");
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
