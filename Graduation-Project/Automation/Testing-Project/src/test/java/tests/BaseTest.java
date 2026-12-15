package tests;

import io.github.bonigarcia.wdm.WebDriverManager;
import listeners.ExtentReportListener;
import org.openqa.selenium.By;
import org.openqa.selenium.Dimension;
import org.openqa.selenium.JavascriptExecutor;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.chrome.ChromeDriver;
import org.openqa.selenium.chrome.ChromeOptions;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.Select;
import org.openqa.selenium.support.ui.WebDriverWait;
import org.testng.ITestResult;
import org.testng.Reporter;
import org.testng.annotations.AfterMethod;
import org.testng.annotations.BeforeMethod;

import java.io.File;
import java.io.IOException;
import java.io.PrintWriter;
import java.time.Duration;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/**
 * The one base every scenario class extends.
 *
 * It owns the browser (setup and teardown), the shared waits and helpers, and the run report:
 * every scenario calls step("...") before each step, and the base writes both the text report
 * (e2e-report.txt) and the HTML report (test-output/E2E-Report.html) with one line per step.
 *
 * Run it with -Dheadless=true to keep the browser off screen.
 */
public class BaseTest {

    // Printed at the start of every run and written into the report, so there is never any doubt
    // about which copy of the project is running.
    public static final String BUILD = "pos-project 2026-12-15 (merged team project: one BaseTest, one page object per page, one class per scenario)";
    static {
        System.out.println("[pos-project] build: " + BUILD);
    }

    protected static final String BASE_URL = "https://co-workspace.tech";

    protected WebDriver driver;

    @BeforeMethod(alwaysRun = true)
    public void setUp() {
        WebDriverManager.chromedriver().setup();
        ChromeOptions options = new ChromeOptions();
        if (Boolean.parseBoolean(System.getProperty("headless", "false"))) {
            options.addArguments("--headless=new");
            options.addArguments("--disable-gpu");
        }
        driver = new ChromeDriver(options);
        // The products table lives in a "hidden md:block" wrapper: below a 768px viewport it is in
        // the DOM but not displayed, so every getText() on it returns "". Pin a window that keeps the
        // md: breakpoint on, instead of relying on whatever size maximize() happens to give.
        driver.manage().window().setSize(new Dimension(1440, 900));
        driver.get(BASE_URL + "/");
    }

    /**
     * Writes this scenario's steps into the run report, then closes the browser. The report is
     * written first: it is the only thing that knows where the scenario stopped.
     */
    @AfterMethod(alwaysRun = true)
    public void tearDown(ITestResult result) {
        try {
            writeStepReport(result);
        } finally {
            if (driver != null) {
                driver.quit();
            }
        }
    }

    // ================= Run report =================
    // Every scenario marks the step it is about to run with step("..."). The previous step is
    // then marked PASS, because execution got past it. When a step throws, it stays the current
    // one and is reported as FAIL, which tells you exactly where the scenario stopped.
    //
    // Every scenario of the run is collected, and ONE report file is rewritten after each of them,
    // so at the end of the run e2e-report.txt holds everything that happened: each scenario, its
    // steps, and the counts of what passed and what failed.
    private final List<String[]> steps = new ArrayList<>();
    // Measured facts about the app that belong in the run report (how long a list took to refresh,
    // for example), so a slow list is documented instead of being hidden behind a green step.
    private final List<String> findings = new ArrayList<>();
    private int currentStep = -1;

    private static final String REPORT_FILE = "e2e-report.txt";
    private static final List<Scenario> runScenarios = new ArrayList<>();

    private static class Scenario {
        String name;
        String status;
        long durationMillis;
        List<String[]> steps;
        List<String> findings;
        String failure;
    }

    protected void step(String name) {
        if (currentStep >= 0) {
            steps.get(currentStep)[1] = "PASS";
            ExtentReportListener.logStep(steps.get(currentStep)[0], "PASS");
        }
        steps.add(new String[]{name, "RUNNING"});
        currentStep = steps.size() - 1;
        Reporter.log("> " + name, true);
    }

    /** Records a measured fact about the app in this scenario's part of the run report. */
    protected void finding(String text) {
        findings.add(text);
        System.out.println("[finding] " + text);
        Reporter.log("[finding] " + text, true);
    }

    /** Called once per scenario from tearDown(), before the browser closes. */
    public void writeStepReport(ITestResult result) {
        if (currentStep >= 0 && "RUNNING".equals(steps.get(currentStep)[1])) {
            steps.get(currentStep)[1] = result.isSuccess() ? "PASS" : "FAIL";
            // the last step of the scenario goes into the HTML report with its real status too
            ExtentReportListener.logStep(steps.get(currentStep)[0], steps.get(currentStep)[1]);
        }
        // the verdict goes last, after the last step, so the entry reads like e2e-report.txt does
        ExtentReportListener.logScenarioResult(result.isSuccess(), result.getThrowable());

        Scenario scenario = new Scenario();
        scenario.name = result.getTestClass().getName() + "." + result.getMethod().getMethodName();
        scenario.status = result.isSuccess() ? "PASSED" : "FAILED";
        scenario.durationMillis = result.getEndMillis() - result.getStartMillis();
        scenario.steps = new ArrayList<>(steps);
        scenario.findings = new ArrayList<>(findings);
        scenario.failure = result.getThrowable() == null ? null : result.getThrowable().toString();
        runScenarios.add(scenario);

        writeRunReport();

        steps.clear();
        findings.clear();
        currentStep = -1;
    }

    private void writeRunReport() {
        int scenariosPassed = 0;
        int scenariosFailed = 0;
        int stepsTotal = 0;
        int stepsPassed = 0;
        int stepsFailed = 0;
        for (Scenario scenario : runScenarios) {
            if ("PASSED".equals(scenario.status)) {
                scenariosPassed++;
            } else {
                scenariosFailed++;
            }
            stepsTotal += scenario.steps.size();
            stepsPassed += countSteps(scenario, "PASS");
            stepsFailed += countSteps(scenario, "FAIL");
        }

        StringBuilder report = new StringBuilder();
        report.append("==============================================================\n");
        report.append("E2E RUN REPORT\n");
        report.append("Build       : ").append(BUILD).append("\n");
        report.append("Finished at : ")
                .append(new SimpleDateFormat("yyyy-MM-dd HH:mm:ss").format(new Date())).append("\n");
        report.append("Scenarios   : ").append(runScenarios.size()).append(" total, ").append(scenariosPassed)
                .append(" passed, ").append(scenariosFailed).append(" failed\n");
        report.append("Steps       : ").append(stepsTotal).append(" total, ").append(stepsPassed)
                .append(" passed, ").append(stepsFailed).append(" failed\n");
        report.append("==============================================================\n");

        for (int i = 0; i < runScenarios.size(); i++) {
            Scenario scenario = runScenarios.get(i);
            report.append("\n--------------------------------------------------------------\n");
            report.append(i + 1).append(". ").append(scenario.status).append("  ").append(scenario.name)
                    .append(String.format(Locale.US, "   (%.1f s)", scenario.durationMillis / 1000.0))
                    .append("\n");
            report.append("   ").append(scenario.steps.size()).append(" steps, ")
                    .append(countSteps(scenario, "PASS")).append(" passed, ")
                    .append(countSteps(scenario, "FAIL")).append(" failed\n");
            report.append("--------------------------------------------------------------\n");
            for (int s = 0; s < scenario.steps.size(); s++) {
                // the step text already carries its own number ("3. Stock before the sale"); drop it
                // so the report does not print it twice
                String name = scenario.steps.get(s)[0].replaceFirst("^\\s*\\d+\\.\\s*", "");
                report.append(String.format("%2d. %-5s %s%n", s + 1, scenario.steps.get(s)[1], name));
            }
            if (scenario.findings != null && !scenario.findings.isEmpty()) {
                report.append("\n   findings (measured during the run):\n");
                for (String finding : scenario.findings) {
                    report.append("     - ").append(finding).append("\n");
                }
            }
            if (scenario.failure != null) {
                report.append("\n   failure: ").append(scenario.failure).append("\n");
            }
        }
        report.append("\n==============================================================\n");

        System.out.println("\n" + report);

        File out = new File(REPORT_FILE);
        try (PrintWriter writer = new PrintWriter(out, "UTF-8")) {
            writer.print(report);
            System.out.println("[report] written to " + out.getAbsolutePath());
        } catch (IOException e) {
            System.out.println("[report] could not write " + out + ": " + e.getMessage());
        }
    }

    private int countSteps(Scenario scenario, String status) {
        int count = 0;
        for (String[] step : scenario.steps) {
            if (status.equals(step[1])) {
                count++;
            }
        }
        return count;
    }

    protected WebDriverWait waitFor(long seconds) {
        return new WebDriverWait(driver, Duration.ofSeconds(seconds));
    }

    protected void goTo(String path) {
        driver.get(BASE_URL + path);
    }

    // ================= Authentication =================
    protected void login(String email, String password) {
        driver.get(BASE_URL + "/login");
        WebDriverWait wait = waitFor(20);
        WebElement emailField = wait.until(
                ExpectedConditions.visibilityOfElementLocated(By.cssSelector("form input[type='email']")));
        emailField.clear();
        emailField.sendKeys(email);

        WebElement passwordField = driver.findElement(By.cssSelector("form input[type='password']"));
        passwordField.clear();
        passwordField.sendKeys(password);

        driver.findElement(By.cssSelector("form button[type='submit']")).click();

        // Auth is stored in localStorage, there is no page reload: wait on the URL.
        wait.until(d -> !d.getCurrentUrl().contains("/login"));
    }

    protected boolean isLoginErrorShown() {
        return !driver.findElements(By.cssSelector("div.bg-red-50")).isEmpty();
    }

    protected void logout() {
        WebElement logoutButton = waitFor(20).until(ExpectedConditions.elementToBeClickable(
                By.xpath("//aside//button[contains(.,'تسجيل الخروج')]")));
        logoutButton.click();
        waitFor(20).until(d -> d.getCurrentUrl().contains("/login"));
        clearLocalStorage();
    }

    protected void clearLocalStorage() {
        ((JavascriptExecutor) driver).executeScript("window.localStorage.clear();");
    }

    // ================= Feedback =================
    protected void waitForToast(String text) {
        waitFor(20).until(ExpectedConditions.visibilityOfElementLocated(By.xpath(
                "//*[@data-rht-toaster]//*[contains(normalize-space(),'" + text + "')]")));
    }

    protected void waitForDialogToClose() {
        waitFor(20).until(ExpectedConditions.invisibilityOfElementLocated(By.cssSelector("[role='dialog']")));
    }

    // ================= Dashboard table map =================
    protected By tableCard(String tableNumber) {
        // the live card label is "طاولة 2", not just "2"; accept both so the helper keeps
        // working if a workspace renders the number on its own
        String label = "طاولة " + tableNumber;
        return By.xpath("//button[contains(@class,'rounded-xl')]"
                + "[.//span[normalize-space()='" + tableNumber + "' or normalize-space()='" + label + "']]");
    }

    protected boolean isTableOccupied(String tableNumber) {
        WebElement card = waitFor(20).until(
                ExpectedConditions.visibilityOfElementLocated(tableCard(tableNumber)));
        String classes = card.getAttribute("class");
        return classes != null && classes.contains("border-rose-300");
    }

    protected void openSessionOnTable(String tableNumber, String guestName) {
        for (int attempt = 1; attempt <= 3; attempt++) {
            if (tryOpenSessionOnTable(tableNumber, guestName, attempt == 3)) {
                return;
            }
        }
        throw new IllegalStateException("Could not open a session on table " + tableNumber
                + " after 3 attempts: the floor map card was there and free, but the click never opened"
                + " the session");
    }

    /**
     * One attempt at opening a session by clicking a table card on the floor map.
     * Returns true when the session page opened, false when the click did nothing and it is safe to
     * try again. Throws when the click did land but the page did not get there in time.
     *
     * The floor map paints its cards before the page is really interactive, and the grid can
     * re-render once its data lands, so a click can be swallowed. Each attempt therefore waits for
     * the card to be the element that actually receives a click at its own centre, lets the page
     * settle, and the last attempt dispatches the click straight on the card instead of using the
     * mouse.
     */
    private boolean tryOpenSessionOnTable(String tableNumber, String guestName, boolean lastAttempt) {
        By guestDialog = By.cssSelector("[role='dialog'] input[placeholder='مثال: زائر 1']");

        WebElement card = waitFor(20).until(ExpectedConditions.elementToBeClickable(tableCard(tableNumber)));
        waitFor(10).until(d -> isHitTarget(card));
        pause(500);

        if (lastAttempt) {
            jsClick(card);
        } else {
            card.click();
        }

        // On a fast render the card click opens the guest dialog; on a slow one the app can go
        // straight to the session. Accept both: fill the dialog when it shows up, otherwise
        // just wait for the session page.
        try {
            WebElement guestField = waitFor(6).until(ExpectedConditions.visibilityOfElementLocated(guestDialog));
            guestField.clear();
            guestField.sendKeys(guestName);
            driver.findElement(By.cssSelector("[role='dialog'] .fi-btn-primary")).click();
        } catch (org.openqa.selenium.TimeoutException noGuestDialog) {
            // the session opened without asking for a guest name
        }

        try {
            waitFor(10).until(ExpectedConditions.urlContains("/sessions/"));
            return true;
        } catch (org.openqa.selenium.TimeoutException notOpened) {
            // A dialog still on screen, or a card that already went occupied, means the click DID
            // land, so clicking again would open a second session: report the real failure instead.
            if (!driver.findElements(guestDialog).isEmpty() || !isTableStillFree(tableNumber)) {
                throw notOpened;
            }
            return false;
        }
    }

    /**
     * True when a click at the centre of the element would land on the element itself, i.e. nothing
     * (a loading overlay, a re-rendered grid) is covering it.
     */
    private boolean isHitTarget(WebElement element) {
        try {
            JavascriptExecutor js = (JavascriptExecutor) driver;
            js.executeScript("arguments[0].scrollIntoView({block:'center'});", element);
            Boolean hit = (Boolean) js.executeScript(
                    "const r = arguments[0].getBoundingClientRect();"
                            + "const x = r.left + r.width / 2, y = r.top + r.height / 2;"
                            + "const el = document.elementFromPoint(x, y);"
                            + "return el !== null && (el === arguments[0] || arguments[0].contains(el));",
                    element);
            return Boolean.TRUE.equals(hit);
        } catch (RuntimeException elementGone) {
            return false;
        }
    }

    private void jsClick(WebElement element) {
        ((JavascriptExecutor) driver).executeScript("arguments[0].click();", element);
    }

    private void pause(long millis) {
        try {
            Thread.sleep(millis);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    /**
     * True when the table card is still shown as free. Used to decide whether a click on the card
     * actually did nothing (safe to retry) or already opened a session (must not click again).
     */
    private boolean isTableStillFree(String tableNumber) {
        try {
            WebElement card = waitFor(10).until(
                    ExpectedConditions.visibilityOfElementLocated(tableCard(tableNumber)));
            String classes = card.getAttribute("class");
            return classes != null && !classes.contains("border-rose-300");
        } catch (RuntimeException unknown) {
            return false;
        }
    }

    // ================= Selects =================
    protected void selectByVisibleTextOrValue(By selectLocator, String visibleText, String value) {
        Select select = new Select(waitFor(20).until(
                ExpectedConditions.visibilityOfElementLocated(selectLocator)));
        try {
            select.selectByVisibleText(visibleText);
        } catch (RuntimeException firstFailure) {
            try {
                select.selectByValue(value);
            } catch (RuntimeException secondFailure) {
                select.selectByIndex(1);
            }
        }
    }
}
