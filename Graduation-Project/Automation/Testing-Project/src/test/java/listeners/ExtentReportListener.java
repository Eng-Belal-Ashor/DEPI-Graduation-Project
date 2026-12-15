package listeners;

import com.aventstack.extentreports.ExtentReports;
import com.aventstack.extentreports.ExtentTest;
import com.aventstack.extentreports.Status;
import com.aventstack.extentreports.reporter.ExtentSparkReporter;
import org.testng.ITestContext;
import org.testng.ITestListener;
import org.testng.ITestResult;

import java.io.File;

/**
 * Writes the HTML version of the run report: one entry per test method, and inside it one line per
 * step() of that scenario, the same lines e2e-report.txt shows, each marked PASS or FAIL.
 *
 * The file is test-output/E2E-Report.html, relative to the project folder, so the path is the same
 * from "mvn test" and from IntelliJ. e2e-report.txt is still written by E2EBaseTest exactly as
 * before: this report is an addition, not a replacement.
 *
 * Register it on a test class with @Listeners(ExtentReportListener.class).
 */
public class ExtentReportListener implements ITestListener {

    private static final String REPORT_PATH = "test-output/E2E-Report.html";

    private static ExtentReports extent;
    private static final ThreadLocal<ExtentTest> test = new ThreadLocal<>();
    // true once the running test has logged at least one step: E2EBaseTest then writes the
    // scenario verdict itself, after the last step, so the verdict is the last line of the entry
    private static final ThreadLocal<Boolean> stepsLogged = ThreadLocal.withInitial(() -> false);

    @Override
    public void onStart(ITestContext context) {
        ExtentSparkReporter sparkReporter = new ExtentSparkReporter(REPORT_PATH);
        extent = new ExtentReports();
        extent.attachReporter(sparkReporter);
        // the same build stamp the console and e2e-report.txt print, so a report can never be
        // mistaken for one from another copy of the project
        extent.setSystemInfo("Build", tests.BaseTest.BUILD);
        extent.setSystemInfo("Suite", context.getSuite().getName());
    }

    @Override
    public void onTestStart(ITestResult result) {
        test.set(extent.createTest(result.getMethod().getMethodName(), result.getTestClass().getName()));
        stepsLogged.set(false);
    }

    @Override
    public void onTestSuccess(ITestResult result) {
        // TestNG reports the result before the @AfterMethod of the test runs, and a test that logs
        // steps writes its own verdict there, after the last step. Only a test without steps (the
        // two flow tests) needs the verdict from here.
        if (!stepsLogged.get()) {
            logScenarioResult(true, null);
        }
    }

    @Override
    public void onTestFailure(ITestResult result) {
        if (!stepsLogged.get()) {
            logScenarioResult(false, result.getThrowable());
        }
    }

    @Override
    public void onTestSkipped(ITestResult result) {
        if (!stepsLogged.get()) {
            Throwable error = result.getThrowable();
            current(result).log(Status.SKIP,
                    error == null ? "Scenario skipped" : "Scenario skipped: " + error.getMessage());
        }
    }

    @Override
    public void onFinish(ITestContext context) {
        extent.flush();
        System.out.println("[extent-report] written to " + new File(REPORT_PATH).getAbsolutePath());
    }

    /**
     * One step line in the current test's entry. Called by BaseTest.step() and by its
     * @AfterMethod, so the HTML shows exactly the steps the text report shows.
     */
    public static void logStep(String stepName, String status) {
        ExtentTest currentTest = test.get();
        if (currentTest == null) {
            // a test class that does not register the listener: nothing to write into
            return;
        }
        stepsLogged.set(true);
        currentTest.log("PASS".equals(status) ? Status.PASS : Status.FAIL, stepName);
    }

    /**
     * The verdict of the scenario, written by BaseTest after its last step. A failure carries
     * the real assertion message and the exception, so the stack trace is in the report too.
     */
    public static void logScenarioResult(boolean success, Throwable error) {
        ExtentTest currentTest = test.get();
        if (currentTest == null) {
            return;
        }
        if (success) {
            currentTest.log(Status.PASS, "Scenario passed");
        } else if (error == null) {
            currentTest.log(Status.FAIL, "Scenario failed");
        } else {
            currentTest.log(Status.FAIL, "Scenario failed: " + error.getMessage());
            currentTest.fail(error);
        }
    }

    /** A method that never started has no entry yet; create one instead of failing on null. */
    private ExtentTest current(ITestResult result) {
        ExtentTest currentTest = test.get();
        if (currentTest == null) {
            currentTest = extent.createTest(result.getMethod().getMethodName(),
                    result.getTestClass().getName());
            test.set(currentTest);
        }
        return currentTest;
    }
}
