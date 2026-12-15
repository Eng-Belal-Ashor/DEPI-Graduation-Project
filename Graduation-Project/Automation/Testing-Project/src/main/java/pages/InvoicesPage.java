package pages;

import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.FindBy;

import java.util.List;


public class InvoicesPage extends BasePage {

    WebDriver driver;
    public InvoicesPage(WebDriver driver) {
        super(driver);
        this.driver = driver;
    }

    // ---------- Filters ----------
    @FindBy(xpath = "//main//button[normalize-space()='اليوم']") WebElement todayFilterButton;
    @FindBy(xpath = "//main//button[normalize-space()='آخر 7 أيام']") WebElement lastWeekFilterButton;
    @FindBy(xpath = "//main//button[normalize-space()='آخر 30 يوم']") WebElement lastMonthFilterButton;
    @FindBy(xpath = "//main//input[contains(@class,'fi-search-input')]") WebElement searchInput;

    // ---------- Table ----------
    @FindBy(xpath = "//main//table//tbody//tr[1]") WebElement firstRow;

    // ================= Filters =================
    public void showToday() { click(todayFilterButton); }
    public void showLastWeek() { click(lastWeekFilterButton); }
    public void showLastMonth() { click(lastMonthFilterButton); }
    public void search(String text) { type(searchInput, text); }
    public void clearSearch() { type(searchInput, ""); }

    // ================= Table =================
    /**
     * One fresh look at the ledger: is this invoice's row on screen right now?
     *
     * It re-queries the page on every call and never keeps a row reference, because the ledger is
     * rebuilt while it is being read (a refetch replaces the rows), and a kept reference goes stale
     * the moment that happens. A row is only counted when it carries text, so a loading skeleton
     * cannot stand in for it.
     */
    public boolean showsInvoice(String invoiceNumber) {
        return rowHasText(invoiceRow(invoiceNumber));
    }

    /** The same fresh look for one customer's invoice row. */
    public boolean showsInvoiceOfCustomer(String customerName) {
        return rowHasText(customerRow(customerName));
    }

    private boolean rowHasText(String rowXpath) {
        for (WebElement row : driver.findElements(By.xpath(rowXpath))) {
            try {
                String text = row.getText();
                if (text != null && !text.trim().isEmpty()) {
                    return true;
                }
            } catch (org.openqa.selenium.StaleElementReferenceException replaced) {
                // the table reloaded between the query and the read: this poll simply sees nothing
            }
        }
        return false;
    }

    /**
     * Reads one invoice's row in a single fresh look and returns {number, date, customer, total}.
     *
     * The ledger is rebuilt under the reader: the row can be there, go away while the list refetches
     * and come back, and the filter can be re-applied by the app itself. Reading the row's cells from
     * one element, in one poll, is what makes the read consistent; a stale element simply means the
     * table reloaded and the next poll tries again.
     */
    public String[] readInvoice(String invoiceNumber, String searchText, long seconds) {
        long deadline = System.currentTimeMillis() + seconds * 1000L;
        do {
            if (searchText != null) {
                try {
                    search(searchText);
                } catch (RuntimeException ignored) {
                    // the box is re-rendered by the refetch; the next poll types into it again
                }
            }
            for (WebElement row : driver.findElements(By.xpath(invoiceRow(invoiceNumber)))) {
                try {
                    String text = row.getText();
                    if (text == null || text.trim().isEmpty()) {
                        continue;
                    }
                    String number = row.findElement(By.xpath("./td[1]")).getText().trim();
                    String date = row.findElement(By.xpath("./td[2]")).getText().trim();
                    String customer = row.findElement(By.xpath("./td[3]")).getText().trim();
                    String totalCell = row.findElement(By.xpath("./td[7]")).getText().trim();
                    return new String[]{number, date, customer, totalCell};
                } catch (org.openqa.selenium.StaleElementReferenceException replaced) {
                    // the table reloaded between finding the row and reading it: poll again
                }
            }
            pause(500);
        } while (System.currentTimeMillis() < deadline);
        throw new IllegalStateException("The invoice " + invoiceNumber + " was not in the ledger after "
                + seconds + " s of polling\n" + describeTable());
    }

    /** The amount in a cell as a number, whichever digits the page uses ("40.5 $" -> 40.5). */
    public static double parseAmount(String cellText) {
        java.util.regex.Matcher matcher = java.util.regex.Pattern
                .compile("(\\d+(?:[.,]\\d+)?)").matcher(asciiDigitsStatic(cellText));
        if (matcher.find()) {
            return Double.parseDouble(matcher.group(1).replace(",", ""));
        }
        throw new IllegalStateException("Could not read an amount from: " + cellText);
    }

    private static String asciiDigitsStatic(String text) {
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

    /** True when the invoice's own row has really rendered; a genuine timeout returns false. */
    public boolean isInvoiceListed(String invoiceNumber) {
        return waitForRow(invoiceRow(invoiceNumber)) != null;
    }

    /** The customer the invoice still shows. The app keeps the name on the invoice after the
     *  customer record is deleted, which is exactly what the scenario checks. */
    public String getCustomerOfInvoice(String invoiceNumber) {
        return cell(invoiceNumber, 3);
    }

    /** The amount collected, read as a number so it can be compared with the payment total. */
    public double getTotalOfInvoice(String invoiceNumber) {
        String text = cell(invoiceNumber, 7);
        java.util.regex.Matcher matcher = java.util.regex.Pattern
                .compile("(\\d+(?:[.,]\\d+)?)").matcher(asciiDigits(text));
        if (matcher.find()) {
            return Double.parseDouble(matcher.group(1).replace(",", ""));
        }
        throw new IllegalStateException("Could not read the total of " + invoiceNumber + ". Cell text was: " + text);
    }

    /** The closing date as the list renders it, e.g. "١٢ ديسمبر ٢٠٢٦" (the time on the next line is dropped). */
    public String getDateOfInvoice(String invoiceNumber) {
        return cell(invoiceNumber, 2).split("\\R")[0].trim();
    }

    /** The number of the first invoice the list shows for one customer. */
    public String getFirstInvoiceNumberOfCustomer(String customerName) {
        for (int attempt = 1; attempt <= 5; attempt++) {
            WebElement row = waitForRow(customerRow(customerName));
            if (row == null) {
                break;
            }
            try {
                return row.findElement(By.xpath("./td[1]")).getText().trim();
            } catch (org.openqa.selenium.StaleElementReferenceException replaced) {
                pause(250);
            }
        }
        throw new IllegalStateException("No invoice is listed for the customer " + customerName
                + "\n" + describeTable());
    }

    private String customerRow(String customerName) {
        return "//main//table//tbody//tr[contains(normalize-space(),'" + customerName + "')]";
    }

    /**
     * Waits for the invoice row to appear and returns how long that took, in milliseconds.
     *
     * The ledger is filled by a client-side request that runs after the page paints, and after a
     * payment or a customer deletion it can take a few seconds before the new row is in the list.
     * Polling here is deliberate: the wait is bounded (the caller says for how long) and the time it
     * really took is returned, so the run report can show the delay instead of hiding it.
     */
    public long waitForInvoice(String invoiceNumber, long seconds) {
        long start = System.currentTimeMillis();
        long deadline = start + seconds * 1000L;
        do {
            if (rowHasText(invoiceRow(invoiceNumber))) {
                return System.currentTimeMillis() - start;
            }
            pause(250);
        } while (System.currentTimeMillis() < deadline);
        return -1;
    }

    /**
     * Polls the ledger for the invoice of one customer, re-querying it on every poll (and re-applying
     * the search when asked to), and returns the milliseconds it took. Used after a change that makes
     * the ledger refetch: the row can be there for a moment, disappear while the list reloads, and
     * come back, so one look is not evidence of anything.
     */
    public long waitForInvoiceOfCustomer(String customerName, long seconds, String searchText) {
        long start = System.currentTimeMillis();
        long deadline = start + seconds * 1000L;
        do {
            if (rowHasText(customerRow(customerName))) {
                return System.currentTimeMillis() - start;
            }
            if (searchText != null) {
                search(searchText);
            }
            pause(500);
        } while (System.currentTimeMillis() < deadline);
        return -1;
    }

    /** The same bounded wait for the first invoice of one customer, returning the milliseconds it took. */
    public long waitForInvoiceOfCustomer(String customerName, long seconds) {
        return waitFor("//main//table//tbody//tr[contains(normalize-space(),'" + customerName + "')]", seconds);
    }

    private long waitFor(String rowXpath, long seconds) {
        long start = System.currentTimeMillis();
        long deadline = start + seconds * 1000L;
        do {
            for (WebElement row : driver.findElements(By.xpath(rowXpath))) {
                String text = row.getText();
                if (text != null && !text.trim().isEmpty()) {
                    return System.currentTimeMillis() - start;
                }
            }
            pause(250);
        } while (System.currentTimeMillis() < deadline);
        throw new IllegalStateException("The invoice did not appear in the ledger within " + seconds
                + " seconds (waited " + (System.currentTimeMillis() - start) + " ms)\n" + describeTable());
    }

    public String getInvoiceRowText(String invoiceNumber) {
        WebElement row = waitForRow(invoiceRow(invoiceNumber));
        if (row == null) {
            throw new IllegalStateException("The invoice " + invoiceNumber + " never showed up in the invoice"
                    + " ledger\n" + describeTable());
        }
        return row.getText();
    }

    /**
     * Today as the date cell renders it: Arabic-Indic digits with the Arabic month name
     * ("١٢ ديسمبر ٢٠٢٦"), so the date on the invoice can be compared with today exactly.
     */
    public String todayAsShownInTheList() {
        String[] months = {"يناير", "فبراير", "مارس", "أبريل", "مايو", "يونيو",
                "يوليو", "أغسطس", "سبتمبر", "أكتوبر", "نوفمبر", "ديسمبر"};
        java.time.LocalDate today = java.time.LocalDate.now();
        return arabicDigits(String.valueOf(today.getDayOfMonth())) + " "
                + months[today.getMonthValue() - 1] + " "
                + arabicDigits(String.valueOf(today.getYear()));
    }

    /** Every row the table holds right now, so a failing assertion can say what the page really had. */
    public String describeTable() {
        List<WebElement> rows = driver.findElements(By.cssSelector("main table tbody tr"));
        StringBuilder out = new StringBuilder("rows in the invoice ledger right now: ").append(rows.size());
        for (int i = 0; i < rows.size(); i++) {
            String text;
            try {
                text = rows.get(i).getText().trim();
            } catch (org.openqa.selenium.StaleElementReferenceException replaced) {
                text = "<the table reloaded while this row was being read>";
            }
            out.append("\n  [").append(i + 1).append("] ")
                    .append(text.isEmpty() ? "<empty row>" : text.replace("\n", " | "));
        }
        return out.toString();
    }

    // ================= Helpers =================
    private static final long ROW_WAIT_SECONDS = 10;

    /**
     * Matches the row by the invoice number as part of its text, not as an exact cell value: the
     * ledger renders the number inside a link whose text carries spacing around it, so an exact
     * span match missed rows that were plainly on screen.
     */
    private String invoiceRow(String invoiceNumber) {
        return "//main//table//tbody//tr[contains(normalize-space(),'" + invoiceNumber + "')]";
    }

    /**
     * Reads one cell of an invoice row, re-finding the row for every attempt: the ledger replaces its
     * rows while the test reads them, so a row reference can go stale between the wait and the read.
     * A stale reference is retried, a row that is really gone is reported as such.
     */
    private String cell(String invoiceNumber, int cellNumber) {
        for (int attempt = 1; attempt <= 5; attempt++) {
            WebElement row = waitForRow(invoiceRow(invoiceNumber));
            if (row == null) {
                break;
            }
            try {
                return row.findElement(By.xpath("./td[" + cellNumber + "]")).getText().trim();
            } catch (org.openqa.selenium.StaleElementReferenceException replaced) {
                pause(250);
            }
        }
        throw new IllegalStateException("The invoice " + invoiceNumber + " never showed up in the invoice"
                + " ledger\n" + describeTable());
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

    /** ٠١٢٣٤٥٦٧٨٩ and ۰۱۲۳۴۵۶۷۸۹ -> 0123456789, so a number reads the same whichever digits the page uses. */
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

    private String arabicDigits(String text) {
        StringBuilder out = new StringBuilder(text.length());
        for (char c : text.toCharArray()) {
            out.append(c >= '0' && c <= '9' ? (char) ('\u0660' + (c - '0')) : c);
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
