package pages;

import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.FindBy;

import java.util.List;
import java.util.NoSuchElementException;


public class CustomersPage extends BasePage {

    WebDriver driver;
    public CustomersPage(WebDriver driver) {
        super(driver);
        this.driver = driver;
    }

    // ---------- Header and search ----------
    @FindBy(xpath = "//main//button[contains(@class,'fi-btn-primary')]") WebElement addCustomerButton;
    @FindBy(xpath = "//main//input[contains(@class,'fi-search-input')]") WebElement searchInput;

    // ---------- Add customer modal (تسجيل عميل جديد) ----------
    @FindBy(xpath = "//div[@role='dialog']//input[@placeholder='مثال: أحمد محمد']") WebElement customerNameInput;
    @FindBy(xpath = "//div[@role='dialog']//input[starts-with(@placeholder,'01')]") WebElement phoneInput;
    @FindBy(xpath = "//div[@role='dialog']//input[@type='email']") WebElement emailInput;
    @FindBy(xpath = "//div[@role='dialog']//textarea") WebElement notesInput;
    @FindBy(xpath = "//div[@role='dialog']//button[contains(@class,'fi-btn-primary')]") WebElement submitModalButton;
    @FindBy(xpath = "//div[@role='dialog']//button[contains(@class,'fi-btn-secondary')]") WebElement cancelModalButton;
    @FindBy(xpath = "//div[@role='dialog']//button[@aria-label='إغلاق']") WebElement closeModalButton;

    // ---------- Delete confirmation modal (حذف العميل) ----------
    @FindBy(xpath = "//div[@role='dialog']//button[contains(@class,'fi-btn-danger')]") WebElement confirmDeleteButton;

    // ================= Header and search =================
    public void clickAddCustomer() { click(addCustomerButton); }
    public void searchCustomer(String text) { type(searchInput, text); }
    public void clearSearch() { type(searchInput, ""); }

    // ================= Add customer modal =================
    public void enterCustomerName(String name) { type(customerNameInput, name); }
    public void enterPhone(String phone) { type(phoneInput, phone); }
    public void enterEmail(String email) { type(emailInput, email); }
    public void enterNotes(String notes) { type(notesInput, notes); }
    public void submitCustomer() { click(submitModalButton); }
    public void cancelModal() { click(cancelModalButton); }
    public void closeModal() { click(closeModalButton); }

    // ================= Delete confirmation =================
    public void confirmDelete() { click(confirmDeleteButton); }

    // ================= Row actions (by customer name) =================
    public void clickDeleteCustomer(String customerName) {
        click(driver.findElement(By.xpath(customerRow(customerName) + "//button[@title='حذف']")));
    }

    // ================= Table =================
    /** True when the customer's own row has really rendered; a genuine timeout returns false. */
    public boolean isCustomerListed(String customerName) {
        return waitForRow(customerRow(customerName)) != null;
    }

    public String getCustomerRowText(String customerName) {
        WebElement row = waitForRow(customerRow(customerName));
        if (row == null) {
            throw new NoSuchElementException("The customer " + customerName
                    + " never showed up in the customers table within " + ROW_WAIT_SECONDS + " s\n" + describeTable());
        }
        return row.getText();
    }

    /**
     * The visits counter of one customer, as the list shows it: the cell reads "0 زيارة", so only the
     * number is taken.
     */
    public int getVisits(String customerName) {
        WebElement row = waitForRow(customerRow(customerName));
        if (row == null) {
            throw new NoSuchElementException("The customer " + customerName
                    + " never showed up in the customers table within " + ROW_WAIT_SECONDS + " s\n" + describeTable());
        }
        return firstNumber(row.findElement(By.xpath("./td[2]")).getText());
    }

    /** The phone the list shows for one customer: the second line of the name cell. */
    public String getPhone(String customerName) {
        return driver.findElement(By.xpath(
                customerRow(customerName) + "//span[contains(@class,'tabular-nums')]")).getText().trim();
    }

    /**
     * How many real customer rows the list shows right now. Only a customer row carries the delete
     * button, so the empty state and the loading skeleton are not counted.
     */
    public int getRowCount() {
        return driver.findElements(By.xpath("//main//table//tbody//tr[.//button[@title='حذف']]")).size();
    }

    /**
     * True when the list holds exactly one customer row and it is this one, which is what a search by
     * the phone or by the name has to leave behind. Polls for a moment because the list re-renders
     * after the box is typed in.
     */
    public boolean isOnlyCustomerListed(String customerName) {
        // One poll level only: isCustomerListed() waits up to ten seconds for the row itself, so
        // calling it from inside this loop would make one slow cycle look like a ten-second stall.
        By row = By.xpath(customerRow(customerName));
        long deadline = System.currentTimeMillis() + ROW_WAIT_SECONDS * 1000L;
        do {
            if (getRowCount() == 1 && !driver.findElements(row).isEmpty()) {
                return true;
            }
            pause(200);
        } while (System.currentTimeMillis() < deadline);
        return false;
    }

    /**
     * Waits for the list to hold no customer row at all, which is what a search for a deleted customer
     * has to leave behind.
     */
    public boolean waitForEmptyList() {
        long deadline = System.currentTimeMillis() + ROW_WAIT_SECONDS * 1000L;
        do {
            if (getRowCount() == 0) {
                return true;
            }
            pause(200);
        } while (System.currentTimeMillis() < deadline);
        return false;
    }

    /** Every row the table holds right now, so a failing assertion can say what the page really had. */
    public String describeTable() {
        List<WebElement> rows = driver.findElements(By.cssSelector("main table tbody tr"));
        StringBuilder out = new StringBuilder("rows in the customers table right now: ").append(rows.size());
        for (int i = 0; i < rows.size(); i++) {
            String text = rows.get(i).getText().trim();
            out.append("\n  [").append(i + 1).append("] ")
                    .append(text.isEmpty() ? "<empty row>" : text.replace("\n", " | "));
        }
        return out.toString();
    }

    // ================= Helpers =================
    private static final long ROW_WAIT_SECONDS = 10;

    private String customerRow(String customerName) {
        return "//main//table//tbody//tr[.//span[normalize-space()='" + customerName + "']]";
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
            pause(200);
        } while (System.currentTimeMillis() < deadline);
        return null;
    }

    /** The first number in a cell, so "0 زيارة" reads as 0 and "1,200 ج.م" as 1200. */
    private int firstNumber(String text) {
        String digits = asciiDigits(text).replace(",", "");
        java.util.regex.Matcher matcher = java.util.regex.Pattern.compile("(\\d+)").matcher(digits);
        if (matcher.find()) {
            return Integer.parseInt(matcher.group(1));
        }
        throw new IllegalStateException("No number in the visits cell: " + text);
    }

    /** ٠١٢٣٤٥٦٧٨٩ and ۰۱۲۳۴۵۶۷۸۹ -> 0123456789, so a count reads the same whichever digits the page uses. */
    private String asciiDigits(String text) {
        StringBuilder out = new StringBuilder(text.length());
        for (char c : text.toCharArray()) {
            if (c >= '\u0660' && c <= '\u0669') {
                out.append((char) ('0' + (c - '\u0660')));
            } else if (c >= '\u06F0' && c <= '\u06F9') {
                out.append((char) ('0' + (c - '\u06F0')));
            } else {
                out.append(c);
            }
        }
        return out.toString();
    }

    private void pause(long millis) {
        try {
            Thread.sleep(millis);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}
