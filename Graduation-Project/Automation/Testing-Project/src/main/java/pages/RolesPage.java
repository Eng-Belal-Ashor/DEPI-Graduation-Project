package pages;

import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.FindBy;


public class RolesPage extends BasePage {

    WebDriver driver;
    public RolesPage(WebDriver driver) {
        super(driver);
        this.driver = driver;
    }

    // ---------- Header and search ----------
    @FindBy(xpath = "//main//button[contains(@class,'fi-btn-primary')]") WebElement addRoleButton;
    @FindBy(xpath = "//main//input[contains(@class,'fi-search-input')]") WebElement searchInput;

    // ---------- Add / edit modal ----------
    @FindBy(xpath = "//div[@role='dialog']//input[contains(@class,'fi-input')]") WebElement roleNameInput;
    @FindBy(xpath = "//div[@role='dialog']//button[contains(@class,'fi-btn-primary')]") WebElement submitModalButton;
    @FindBy(xpath = "//div[@role='dialog']//button[contains(@class,'fi-btn-secondary')]") WebElement cancelModalButton;
    @FindBy(xpath = "//div[@role='dialog']//button[@aria-label='إغلاق']") WebElement closeModalButton;

    // ---------- Delete confirmation modal ----------
    @FindBy(xpath = "//div[@role='dialog']//button[contains(@class,'fi-btn-danger')]") WebElement confirmDeleteButton;

    // ================= Header and search =================
    public void clickAddRole() { click(addRoleButton); }
    public void searchRole(String text) { type(searchInput, text); }

    // ================= Row actions (by role name) =================
    public void clickEditRole(String roleName) {
        click(driver.findElement(By.xpath("//main//table//tr[.//p[normalize-space()='" + roleName + "']]//button[@title='تعديل']")));
    }
    public void clickDeleteRole(String roleName) {
        click(driver.findElement(By.xpath("//main//table//tr[.//p[normalize-space()='" + roleName + "']]//button[@title='حذف']")));
    }

    // ================= Add / edit modal =================
    public void enterRoleName(String name) { type(roleNameInput, name); }
    public void submitRoleModal(){ click(submitModalButton); }
    public void cancelModal(){ click(cancelModalButton); }
    public void closeModal(){ click(closeModalButton); }

    // ================= Permissions =================
    public void toggleWholeGroup(String groupName) {
        click(driver.findElement(By.xpath("//div[@role='dialog']//button[.//span[normalize-space()='" + groupName + "']]")));
    }
    public void togglePermission(String permissionLabel) {
        click(driver.findElement(By.xpath("//div[@role='dialog']//label[.//span[normalize-space()='" + permissionLabel + "']]//input[@type='checkbox']")));
    }

    // ================= Delete confirmation =================
    public void confirmDelete() { click(confirmDeleteButton); }
}
