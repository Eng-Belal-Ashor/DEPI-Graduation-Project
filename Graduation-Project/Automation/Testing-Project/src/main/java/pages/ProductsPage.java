package pages;

import org.openqa.selenium.By;
import org.openqa.selenium.Keys;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.FindBy;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.Select;

import java.util.List;
import java.util.NoSuchElementException;

public class ProductsPage extends BasePage {

    WebDriver driver;

    public ProductsPage(WebDriver driver) {
        super(driver);
        this.driver = driver;
    }

    // ---------- Page ----------
    @FindBy(xpath = "//main//button[normalize-space()='صنف جديد']") WebElement addProductButton;

    // ---------- Add product modal (إضافة صنف جديد) ----------
    private final By dialog = By.cssSelector("[role='dialog']");
    // Each field is found from its own label, taking the first input/select that follows it.
    // An ancestor-div lookup was wrong here: "//div[.//label[...]]" matches every ancestor of the
    // label too, so it resolved to the wrong field (the price landed in the name box, and the unit
    // dropdown resolved to the category one). The price label carries the workspace currency, so it
    // is matched on "السعر" alone and survives a currency change.
    private final By nameInput = fieldAfterLabel("اسم الصنف", "input");
    private final By priceInput = fieldAfterLabelPrefix("السعر", "input");
    private final By categorySelect = fieldAfterLabel("التصنيف", "select");
    private final By quantityInput = fieldAfterLabel("الكمية الحالية", "input");
    private final By minimumInput = fieldAfterLabel("الحد الأدنى", "input");
    private final By unitSelect = fieldAfterLabel("الوحدة", "select");

    private By fieldAfterLabel(String label, String tag) {
        return By.xpath("//div[@role='dialog']//label[normalize-space()='" + label + "']/following::" + tag + "[1]");
    }

    private By fieldAfterLabelPrefix(String labelPrefix, String tag) {
        return By.xpath("//div[@role='dialog']//label[starts-with(normalize-space(),'" + labelPrefix + "')]/following::"
                + tag + "[1]");
    }
    private final By submitButton = By.cssSelector("[role='dialog'] .fi-btn-primary");
    private final By dangerButton = By.cssSelector("[role='dialog'] .fi-btn-danger");

    // ================= Add product =================
    public void clickAddProduct() { click(addProductButton); }

    public void enterName(String name) {
        wait.until(ExpectedConditions.visibilityOfElementLocated(nameInput));
        type(driver.findElement(nameInput), name);
    }

    public void enterPrice(String price) { type(driver.findElement(priceInput), price); }

    public void selectCategory(String visibleText) {
        new Select(driver.findElement(categorySelect)).selectByVisibleText(visibleText);
    }

    public void enterQuantity(String quantity) { type(driver.findElement(quantityInput), quantity); }

    public void enterMinimum(String minimum) { type(driver.findElement(minimumInput), minimum); }

    public void selectUnit(String visibleText) {
        new Select(driver.findElement(unitSelect)).selectByVisibleText(visibleText);
    }

    public void submitProduct() { click(driver.findElement(submitButton)); }

    public boolean isAddProductModalOpen() {
        return !driver.findElements(dialog).isEmpty();
    }

    // ================= Edit (used to put a product back between runs) =================
    private final By editButtonInRow = By.xpath(".//button[@title='تعديل']");
    private final By saveEditButton = By.cssSelector("[role='dialog'] .fi-btn-primary");
    private final By cancelEditButton = By.cssSelector("[role='dialog'] .fi-btn-secondary");

    public void openEdit(String name) {
        WebElement row = waitForProductRow(name);
        if (row == null) {
            throw new NoSuchElementException("The product " + name + " never showed up in the products table"
                    + " within " + ROW_WAIT_SECONDS + " s\n" + describeTable());
        }
        click(row.findElement(editButtonInRow));
        wait.until(ExpectedConditions.visibilityOfElementLocated(quantityInput));
    }

    public void cancelEdit() {
        click(driver.findElement(cancelEditButton));
        wait.until(ExpectedConditions.invisibilityOfElementLocated(dialog));
    }

    /**
     * The current stock and minimum, as the edit form shows them: {الكمية الحالية, الحد الأدنى}.
     * Opening and cancelling the form reads them without changing anything.
     */
    public String[] getStockAndMinimum(String name) {
        openEdit(name);
        String quantity = driver.findElement(quantityInput).getAttribute("value");
        String minimum = driver.findElement(minimumInput).getAttribute("value");
        cancelEdit();
        return new String[]{quantity, minimum};
    }

    /** Sets the stock and the minimum and saves, so a run can leave the product as it found it. */
    public void setStockAndMinimum(String name, String quantity, String minimum) {
        openEdit(name);
        replaceValue(driver.findElement(quantityInput), quantity);
        replaceValue(driver.findElement(minimumInput), minimum);
        click(driver.findElement(saveEditButton));
        wait.until(ExpectedConditions.invisibilityOfElementLocated(dialog));
    }

    private void replaceValue(WebElement field, String value) {
        field.clear();
        String current = field.getAttribute("value");
        if (current == null || current.isEmpty()) {
            field.sendKeys(value);
            return;
        }
        // clear() does not always empty a number input, so overwrite the selection instead
        field.sendKeys(Keys.chord(Keys.CONTROL, "a"));
        field.sendKeys(value);
    }

    // ================= Table =================
    /** True when the product's own row has really rendered; a genuine timeout returns false. */
    public boolean isProductListed(String name) {
        return waitForProductRow(name) != null;
    }

    public String getRowText(String name) {
        WebElement row = waitForProductRow(name);
        if (row == null) {
            throw new NoSuchElementException("The product " + name + " never showed up in the products table"
                    + " within " + ROW_WAIT_SECONDS + " s\n" + describeTable());
        }
        return row.getText();
    }

    private final By tableRows = By.cssSelector("main table tbody tr");
    private final By emptyState = By.xpath("//main//*[contains(normalize-space(),'لا توجد')]");

    /** The page's normal wait, as BasePage uses it. */
    private static final long ROW_WAIT_SECONDS = 10;

    /**
     * The products table is filled by a client-side request, and the page paints a loading skeleton
     * first: a real table with six rows whose cells hold only empty placeholder divs. So "main table
     * tbody tr" is already true while the list is still loading, and waiting on it alone let the suite
     * look for a product before /api/products had rendered. The wait below accepts only a row that
     * carries real text, or the empty state, so the skeleton no longer satisfies it.
     *
     * The table also lives in a "hidden md:block" wrapper, so below a 768px viewport it is in the DOM
     * but not displayed and every getText() on it returns "". The tests pin the window to 1440x900
     * (BaseTest) so the md: breakpoint keeps the table visible.
     */
    public void waitForTableToRender() {
        wait.until(d -> !d.findElements(By.cssSelector("main table")).isEmpty());
        wait.until(d -> hasRenderedRow(d) || !d.findElements(emptyState).isEmpty());
    }

    private boolean hasRenderedRow(WebDriver d) {
        for (WebElement row : d.findElements(tableRows)) {
            if (!rowText(row).isEmpty()) {
                return true;
            }
        }
        return false;
    }

    /**
     * Polls for the row of one product until it appears, up to the page's normal wait timeout, and
     * only accepts a row that carries text, so a skeleton row can never stand in for it.
     * Returns null when the row never showed up.
     */
    private WebElement waitForProductRow(String name) {
        long deadline = System.currentTimeMillis() + ROW_WAIT_SECONDS * 1000L;
        do {
            for (WebElement row : driver.findElements(productRow(name))) {
                if (!rowText(row).isEmpty()) {
                    return row;
                }
            }
            pause(200);
        } while (System.currentTimeMillis() < deadline);
        return null;
    }

    private String rowText(WebElement row) {
        String text = row.getText();
        return text == null ? "" : text.trim();
    }

    private void pause(long millis) {
        try {
            Thread.sleep(millis);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    /** Every row the table holds right now, so a failing assertion can say what the page really had. */
    public String describeTable() {
        List<WebElement> rows = driver.findElements(tableRows);
        StringBuilder out = new StringBuilder("rows in the products table right now: ").append(rows.size());
        for (int i = 0; i < rows.size(); i++) {
            String text = rowText(rows.get(i));
            out.append("\n  [").append(i + 1).append("] ")
                    .append(text.isEmpty() ? "<empty row>" : text.replace("\n", " | "));
        }
        return out.toString();
    }

    public boolean isLowStock(String name) {
        return getRowText(name).contains("منخفض");
    }

    public String getLowStockKpi() {
        WebElement card = driver.findElement(By.xpath(
                "//*[contains(normalize-space(text()),'أصناف تحت الحد الأدنى')]/ancestor::div[1]"));
        return card.getText();
    }

    // ================= Delete (cleanup) =================
    /**
     * Deletes a product and waits until it is really gone from the table. The row carries one action
     * button (the delete icon) and the app then asks for confirmation in a dialog; the list itself is
     * refetched a moment after the confirmation, so reading the table straight after the click can
     * still show the deleted row. If the refetch does not happen, one reload of the page settles it.
     */
    public void deleteProduct(String name) {
        WebElement row = waitForProductRow(name);
        if (row == null) {
            throw new IllegalStateException("The product " + name + " is not in the table, so it cannot be deleted\n"
                    + describeTable());
        }
        List<WebElement> buttons = row.findElements(By.tagName("button"));
        if (buttons.isEmpty()) {
            throw new IllegalStateException("No action button in the row of product: " + name);
        }
        click(buttons.get(buttons.size() - 1));
        wait.until(ExpectedConditions.visibilityOfElementLocated(dangerButton));
        click(driver.findElement(dangerButton));
        if (waitForRowToDisappear(name, 10)) {
            return;
        }
        driver.navigate().refresh();
        waitForTableToRender();
        if (waitForRowToDisappear(name, 10)) {
            return;
        }
        throw new IllegalStateException("The product " + name + " is still in the table after it was deleted\n"
                + describeTable());
    }

    /** True once the product's row is gone, polling for up to the given number of seconds. */
    private boolean waitForRowToDisappear(String name, long seconds) {
        long deadline = System.currentTimeMillis() + seconds * 1000L;
        do {
            if (driver.findElements(productRow(name)).isEmpty()) {
                return true;
            }
            pause(250);
        } while (System.currentTimeMillis() < deadline);
        return false;
    }

    // ================= Helpers =================
    private By productRow(String name) {
        return By.xpath("//main//table//tbody//tr[.//*[contains(normalize-space(),'" + name + "')]]");
    }
}
