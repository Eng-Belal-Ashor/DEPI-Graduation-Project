package pages;

import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.FindBy;
import org.openqa.selenium.support.ui.ExpectedConditions;


public class ShiftsPage extends BasePage {

    WebDriver driver;
    public ShiftsPage(WebDriver driver) {
        super(driver);
        this.driver = driver;
    }

    // ---------- Start shift (no open shift) ----------
    @FindBy(xpath = "//main//button[normalize-space()='بدء وردية']") WebElement startShiftButton;
    @FindBy(xpath = "//main//button[normalize-space()='بدء وردية الآن']") WebElement startShiftNowButton;

    // ---------- Start shift modal (بدء وردية جديدة) ----------
    @FindBy(xpath = "//div[@role='dialog']//input[@type='number']") WebElement openingCashInput;
    @FindBy(xpath = "//div[@role='dialog']//textarea") WebElement startNotesInput;
    @FindBy(xpath = "//div[@role='dialog']//button[normalize-space()='بدء الوردية']") WebElement confirmStartShiftButton;

    // ---------- Active shift banner ----------
    @FindBy(xpath = "//main//button[contains(.,'إغلاق الدرج وإنهاء الوردية')]") WebElement closeDrawerButton;

    // ---------- Search ----------
    @FindBy(xpath = "//main//input[@placeholder='البحث باسم الموظف أو الملاحظات...']") WebElement searchInput;

    // ---------- Table ----------
    @FindBy(xpath = "//main//table//tbody//tr[1]") WebElement firstRow;
    @FindBy(xpath = "//main//table//tbody//button[normalize-space()='إنهاء']") WebElement endShiftRowButton;

    // ---------- Pagination ----------
    @FindBy(xpath = "//main//button[@aria-label='الصفحة السابقة']") WebElement previousPageButton;
    @FindBy(xpath = "//main//button[@aria-label='الصفحة التالية']") WebElement nextPageButton;

    // ---------- Close shift modal (جرد الدرج وإنهاء الوردية) ----------
    @FindBy(xpath = "//div[@role='dialog']//input[@type='number']") WebElement actualCashInput;
    @FindBy(xpath = "//div[@role='dialog']//textarea") WebElement closingNotesInput;
    @FindBy(xpath = "//div[@role='dialog']//button[normalize-space()='تأكيد إغلاق الوردية']") WebElement confirmCloseShiftButton;
    @FindBy(xpath = "//div[@role='dialog']//button[normalize-space()='إلغاء']") WebElement cancelModalButton;
    @FindBy(xpath = "//div[@role='dialog']//button[@aria-label='إغلاق']") WebElement closeModalButton;

    // ================= Start shift =================
    public void clickStartShift() { click(startShiftButton); }
    public void clickStartShiftNow() { click(startShiftNowButton); }
    public void enterOpeningCash(String amount) { type(openingCashInput, amount); }
    public void enterStartNotes(String notes) { type(startNotesInput, notes); }
    public void confirmStartShift() { click(confirmStartShiftButton); }

    // ================= Close shift =================
    public void clickCloseDrawer() { click(closeDrawerButton); }
    public void clickEndShiftInRow() { click(endShiftRowButton); }
    public void enterActualCash(String amount) { type(actualCashInput, amount); }
    public void enterClosingNotes(String notes) { type(closingNotesInput, notes); }
    public void confirmCloseShift() { click(confirmCloseShiftButton); }
    public void cancelModal() { click(cancelModalButton); }
    public void closeModal() { click(closeModalButton); }

    // ================= Search =================
    public void search(String text) { type(searchInput, text); }

    // ================= Table =================
    public void clickFirstRow() { click(firstRow); }

    // ================= Pagination =================
    public void goToPreviousPage() { click(previousPageButton); }
    public void goToNextPage() { click(nextPageButton); }
    public void goToPage(int pageNumber) {
        click(driver.findElement(By.xpath("//main//button[contains(@class,'w-8') and normalize-space()='" + pageNumber + "']")));
    }
private final By activeShiftBanner = By.xpath("//main//button[contains(.,'إغلاق الدرج وإنهاء الوردية')]");
    private final By startShiftNow = By.xpath("//main//button[normalize-space()='بدء وردية الآن']");

    public boolean isShiftActive() {
        return !driver.findElements(activeShiftBanner).isEmpty();
    }

    public void waitForActiveShift() {
        wait.until(ExpectedConditions.visibilityOfElementLocated(activeShiftBanner));
    }

    /**
     * The shifts page renders neither the active-shift banner nor the start button for about a
     * second after the URL changes. Checking isShiftActive() before that returns false even when a
     * shift is open, which would skip the cleanup and then wait forever for the start button.
     */
    private void waitForShiftsPage() {
        wait.until(d -> isShiftActive() || !d.findElements(startShiftNow).isEmpty());
    }

    /**
     * Waits for the shifts page to paint, then says whether a shift is open. Reading isShiftActive()
     * straight after goTo() returns false even when a shift is open, because the page renders neither
     * the banner nor the start button for about a second.
     */
    public boolean hasActiveShift() {
        waitForShiftsPage();
        return isShiftActive();
    }

    public String getFirstRowText() {
        wait.until(ExpectedConditions.visibilityOf(firstRow));
        return firstRow.getText();
    }

    /**
     * Reads "الكاش المتوقع في الدرج" from the close-shift modal.
     */
    public double getExpectedCash() {
        wait.until(ExpectedConditions.visibilityOfElementLocated(By.cssSelector("[role='dialog']")));
        String text;
        if (!driver.findElements(By.cssSelector("[role='dialog'] .fi-modal-body")).isEmpty()) {
            text = driver.findElement(By.cssSelector("[role='dialog'] .fi-modal-body")).getText();
        } else {
            text = driver.findElement(By.cssSelector("[role='dialog']")).getText();
        }
        String[] lines = text.split("\\R");
        for (int i = 0; i < lines.length; i++) {
            if (lines[i].contains("الكاش المتوقع")) {
                java.util.regex.Matcher m = java.util.regex.Pattern
                        .compile("(\\d+(?:\\.\\d+)?)").matcher(lines[i]);
                if (m.find()) {
                    return Double.parseDouble(m.group(1));
                }
                if (i + 1 < lines.length) {
                    java.util.regex.Matcher next = java.util.regex.Pattern
                            .compile("(\\d+(?:\\.\\d+)?)").matcher(lines[i + 1]);
                    if (next.find()) {
                        return Double.parseDouble(next.group(1));
                    }
                }
            }
        }
        throw new IllegalStateException("Could not read الكاش المتوقع from the close-shift modal. Text was:\n" + text);
    }

    public void enterActualCashAndConfirm(String amount) {
        enterActualCash(amount);
        confirmCloseShift();
    }

    /**
     * Leaves the account with no open shift, so the scenario starts from a known state.
     *
     * The shifts page only renders the "بدء وردية الآن" button while no shift is open.
     * If a shift is left open (by an earlier failed run, or by hand), that button does not
     * exist and the test would wait for it forever. So an open shift is closed first, using
     * the expected cash the dialog itself shows, which books no drawer difference.
     */
    public void closeOpenShiftIfAny() {
        waitForShiftsPage();
        if (!isShiftActive()) {
            return;
        }
        clickCloseDrawer();
        double expected = getExpectedCash();
        enterActualCashAndConfirm(String.format(java.util.Locale.US, "%.2f", expected));
        wait.until(ExpectedConditions.invisibilityOfElementLocated(By.cssSelector("[role='dialog']")));
        wait.until(d -> !isShiftActive());
    }
}
