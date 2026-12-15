package pages;

import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.FindBy;


public class LoginPage extends BasePage {

    WebDriver driver;
    public LoginPage(WebDriver driver) {
        super(driver);
        this.driver = driver;
    }

    // ---------- Form ----------
    @FindBy(css = "form input[type='email']") WebElement emailField;
    @FindBy(css = "form input[type='password']") WebElement passwordField;
    @FindBy(css = "form button[type='button']") WebElement showPasswordButton;
    @FindBy(css = "form input[type='checkbox']") WebElement rememberMeCheckbox;
    @FindBy(css = "form a[href='#']") WebElement forgotPasswordLink;
    @FindBy(css = "form button[type='submit']") WebElement loginButton;

    // ---------- Other links ----------
    @FindBy(css = "aside a[href='/landing']") WebElement sideLogoLink;
    @FindBy(css = "main a[href='/landing']") WebElement mobileLogoLink;
    @FindBy(css = "a[href='/admin/login']") WebElement adminLoginLink;
    @FindBy(css = "main a[href*='moustafagebreel.online']") WebElement developerLinkMain;
    @FindBy(css = "aside a[href*='moustafagebreel.online']") WebElement developerLinkSide;

    // ---------- Texts ----------
    @FindBy(css = "main h2") WebElement titleText;
    @FindBy(xpath = "//form//label[input[@type='checkbox']]") WebElement rememberMeLabel;

    // ================= Actions =================
    public void enterEmail(String text) { type(emailField, text); }
    public void enterPassword(String text) { type(passwordField, text); }
    public void clickShowPassword() { click(showPasswordButton); }
    public void checkRememberMe() { if (!rememberMeCheckbox.isSelected()) click(rememberMeCheckbox); }
    public void uncheckRememberMe() { if (rememberMeCheckbox.isSelected()) click(rememberMeCheckbox); }
    public void clickForgotPassword() { click(forgotPasswordLink); }
    public void clickLogin() { click(loginButton); }
    public void clickSideLogo() { click(sideLogoLink); }
    public void clickMobileLogo() { click(mobileLogoLink); }
    public void clickAdminLogin() { click(adminLoginLink); }
    public void clickDeveloperLink() { click(developerLinkMain); }

}
