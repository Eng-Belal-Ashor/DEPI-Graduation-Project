package pages;

import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.ui.ExpectedConditions;

public class NotificationsPage extends BasePage {

    WebDriver driver;

    public NotificationsPage(WebDriver driver) {
        super(driver);
        this.driver = driver;
    }

    private final By bellButton = By.cssSelector("header button.relative");
    private final By panel = By.cssSelector("div.max-h-96");

    // ================= Panel =================
    public void openPanel() {
        click(driver.findElement(bellButton));
        wait.until(ExpectedConditions.visibilityOfElementLocated(panel));
        waitForPanelToLoad();
    }

    /**
     * The panel opens with its count while the list is still loading ("جاري التحميل...").
     * Wait for that placeholder to disappear before anything is read from the panel.
     */
    private void waitForPanelToLoad() {
        By loading = By.xpath("//div[contains(@class,'max-h-96')][contains(normalize-space(),'جاري التحميل')]");
        wait.until(ExpectedConditions.invisibilityOfElementLocated(loading));
    }

    public void closePanel() {
        click(driver.findElement(bellButton));
    }

    public String getBellText() {
        return driver.findElement(bellButton).getText();
    }

    public int getBellBadgeCount() {
        String text = getBellText().trim();
        if (text.isEmpty()) {
            return 0;
        }
        String digits = text.replaceAll("[^0-9]", "");
        return digits.isEmpty() ? 0 : Integer.parseInt(digits);
    }

    public boolean hasAlertContaining(String text) {
        return !driver.findElements(By.xpath(
                "//div[contains(@class,'max-h-96')]//*[contains(normalize-space(),'" + text + "')]")).isEmpty();
    }

    public String getPanelText() {
        WebElement element = driver.findElement(panel);
        return element.getText();
    }
}
