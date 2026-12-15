package pages;

import org.openqa.selenium.By;
import org.openqa.selenium.JavascriptExecutor;
import org.openqa.selenium.StaleElementReferenceException;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.PageFactory;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.WebDriverWait;

import java.time.Duration;

public class BasePage {
    WebDriver driver;
    WebDriverWait wait;

    public BasePage(WebDriver driver){
        this.driver = driver;
        wait = new WebDriverWait(driver, Duration.ofSeconds(10));
        PageFactory.initElements(driver, this);
    }

    void click(WebElement element){
        wait.until(ExpectedConditions.elementToBeClickable(element));
        try { Thread.sleep(100); } catch (InterruptedException e) {}
        element.click();
        try { Thread.sleep(100); } catch (InterruptedException e) {}
    }

    /**
     * Clicks an element that the page may re-render between the wait and the click (the invoice
     * ledger and the menu grid are rebuilt every time an item changes). A stale reference is not a
     * failure: the row was replaced by an identical one, so find it again and click the new node.
     */
    void click(By locator) {
        for (int attempt = 1; ; attempt++) {
            WebElement element = wait.until(ExpectedConditions.elementToBeClickable(locator));
            try { Thread.sleep(100); } catch (InterruptedException e) { Thread.currentThread().interrupt(); }
            try {
                element.click();
                try { Thread.sleep(100); } catch (InterruptedException e) { Thread.currentThread().interrupt(); }
                return;
            } catch (StaleElementReferenceException reRendered) {
                if (attempt >= 3) {
                    throw reRendered;
                }
            }
        }
    }

    void scrollToElement(WebElement element, WebDriver driver){
        JavascriptExecutor js = (JavascriptExecutor) driver;
        js.executeScript("arguments[0].scrollIntoView(true);", element);
    }

    void type(WebElement element, String text){
        wait.until(ExpectedConditions.visibilityOf(element));
        element.clear();
        element.sendKeys(text);
    }
}
