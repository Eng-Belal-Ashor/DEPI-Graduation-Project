package pages;

import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.FindBy;
import org.openqa.selenium.support.ui.Select;


public class LandingPage extends BasePage {

    WebDriver driver;
    public LandingPage(WebDriver driver) {
        super(driver);
        this.driver = driver;
    }

    // ---------- Header ----------
    @FindBy(xpath = "//header//a[@href='/']") WebElement logoLink;
    @FindBy(xpath = "//header//nav//button[normalize-space()='المميزات']") WebElement featuresButton;
    @FindBy(xpath = "//header//nav//button[normalize-space()='الباقات والأسعار']") WebElement pricingButton;
    @FindBy(xpath = "//header//button[normalize-space()='English']") WebElement languageButton;
    @FindBy(xpath = "//header//a[@href='/login']") WebElement loginButton;
    @FindBy(xpath = "//header//button[normalize-space()='اطلب عرضاً حياً']") WebElement headerDemoButton;

    // ---------- Hero ----------
    @FindBy(xpath = "//button[normalize-space()='اطلب عرضاً حياً للنظام']") WebElement heroDemoButton;

    // ---------- FAQ (accordion buttons, matched by the start of the question) ----------
    @FindBy(xpath = "//section[@id='faq']//button[contains(.,'هل يعمل Co-Workspace')]") WebElement faqDevicesButton;
    @FindBy(xpath = "//section[@id='faq']//button[contains(.,'كيف يتم حساب الجلسات')]") WebElement faqInvoiceButton;
    @FindBy(xpath = "//section[@id='faq']//button[contains(.,'هل يمكن طباعة الفواتير')]") WebElement faqPrintButton;
    @FindBy(xpath = "//section[@id='faq']//button[contains(.,'كيف تعمل إدارة الفروع')]") WebElement faqBranchesButton;
    @FindBy(xpath = "//section[@id='faq']//button[contains(.,'كيف يحمي نظام الورديات')]") WebElement faqShiftsButton;
    @FindBy(xpath = "//section[@id='faq']//button[contains(.,'كيف أشترك')]") WebElement faqSubscribeButton;

    // ---------- Pricing (Basic, Premium, Enterprise) ----------
    @FindBy(xpath = "(//section[@id='pricing']//button)[1]") WebElement basicPlanDemoButton;
    @FindBy(xpath = "(//section[@id='pricing']//button)[2]") WebElement premiumPlanDemoButton;
    @FindBy(xpath = "//section[@id='pricing']//button[normalize-space()='تواصل معنا للتجهيز']") WebElement enterpriseContactButton;

    // ---------- Final call to action ----------
    @FindBy(xpath = "//button[normalize-space()='اطلب عرضاً حياً الآن']") WebElement finalDemoButton;

    // ---------- Footer ----------
    @FindBy(xpath = "//footer//a[@href='/login']") WebElement footerLoginLink;
    @FindBy(xpath = "//footer//a[contains(@href,'moustafagebreel.online')]") WebElement developerLink;

    // ---------- Live demo modal (opens from any "request demo" button) ----------
    @FindBy(xpath = "//form[.//button[contains(.,'إرسال طلب العرض الحي')]]") WebElement demoForm;
    @FindBy(xpath = "//form//input[@type='text'][1]") WebElement fullNameField;
    @FindBy(xpath = "//form//input[@type='email']") WebElement workEmailField;
    @FindBy(xpath = "//form//input[@type='tel']") WebElement phoneField;
    @FindBy(xpath = "(//form//input[@type='text'])[2]") WebElement workspaceNameField;
    @FindBy(xpath = "(//form//select)[1]") WebElement branchesDDL;      // values: 1, 2-3, 4+
    @FindBy(xpath = "(//form//select)[2]") WebElement businessTypeDDL;  // 4 options
    @FindBy(xpath = "//form//button[contains(.,'إرسال طلب العرض الحي')]") WebElement submitDemoButton;
    @FindBy(xpath = "//button[@aria-label='Close modal']") WebElement closeModalButton;

    // ================= Header actions =================
    public void clickLogo() { click(logoLink); }
    public void clickFeaturesNav() { click(featuresButton); }
    public void clickPricingNav() { click(pricingButton); }
    public void clickLanguageButton() { click(languageButton); }
    public void clickHeaderLogin() { click(loginButton); }
    public void clickHeaderDemo() { click(headerDemoButton); }

    // ================= Hero / CTA actions =================
    public void clickHeroDemo() { click(heroDemoButton); }
    public void clickFinalDemo() { click(finalDemoButton); }

    // ================= FAQ actions =================
    public void clickFaqDevices() { click(faqDevicesButton); }
    public void clickFaqInvoice() { click(faqInvoiceButton); }
    public void clickFaqPrint() { click(faqPrintButton); }
    public void clickFaqBranches() { click(faqBranchesButton); }
    public void clickFaqShifts() { click(faqShiftsButton); }
    public void clickFaqSubscribe() { click(faqSubscribeButton); }

    // ================= Pricing actions =================
    public void clickBasicPlanDemo() { click(basicPlanDemoButton); }
    public void clickPremiumPlanDemo() { click(premiumPlanDemoButton); }
    public void clickEnterpriseContact() { click(enterpriseContactButton); }

    // ================= Footer actions =================
    public void clickFooterLogin() { click(footerLoginLink); }
    public void clickDeveloperLink() { click(developerLink); }

    // ================= Demo modal actions =================
    public void enterFullName(String text) { type(fullNameField, text); }
    public void enterWorkEmail(String text) { type(workEmailField, text); }
    public void enterPhone(String text) { type(phoneField, text); }
    public void enterWorkspaceName(String text) { type(workspaceNameField, text); }

    public void selectBranches(int index) {
        Select ddl = new Select(branchesDDL);
        ddl.selectByIndex(index);
    }

    public void selectBranchesByValue(String value) {
        Select ddl = new Select(branchesDDL);
        ddl.selectByValue(value);
    }

    public void selectBusinessType(int index) {
        Select ddl = new Select(businessTypeDDL);
        ddl.selectByIndex(index);
    }

    public void submitDemoForm() { click(submitDemoButton); }
    public void closeModal() { click(closeModalButton); }

    public boolean isDemoFormDisplayed() {
        return demoForm.isDisplayed();
    }
}
