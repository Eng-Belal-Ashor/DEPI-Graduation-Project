package pages;

import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.FindBy;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.Select;

import java.util.ArrayList;
import java.util.List;


public class SessionsPage extends BasePage {

    WebDriver driver;
    public SessionsPage(WebDriver driver) {
        super(driver);
        this.driver = driver;
    }

    // ---------- Header, tabs, search ----------
    @FindBy(xpath = "//main//button[normalize-space()='جلسة جديدة']") WebElement newSessionButton;
    @FindBy(xpath = "//main//button[contains(.,'الجلسات المفتوحة')]") WebElement openSessionsTab;
    @FindBy(xpath = "//main//button[contains(.,'الجلسات المغلقة')]") WebElement closedSessionsTab;
    @FindBy(xpath = "//main//input[@placeholder='البحث برقم الجلسة أو اسم العميل...']") WebElement searchInput;

    // ---------- Table ----------
    @FindBy(xpath = "//main//table//tbody//tr[1]") WebElement firstRow;

    // ---------- Pagination (closed tab) ----------
    @FindBy(xpath = "//main//button[@aria-label='الصفحة السابقة']") WebElement previousPageButton;
    @FindBy(xpath = "//main//button[@aria-label='الصفحة التالية']") WebElement nextPageButton;
    @FindBy(xpath = "//main//button[contains(@class,'w-8') and normalize-space()='1']") WebElement page1Button;
    @FindBy(xpath = "//main//button[contains(@class,'w-8') and normalize-space()='2']") WebElement page2Button;
    @FindBy(xpath = "//main//button[contains(@class,'w-8') and normalize-space()='3']") WebElement page3Button;

    // ---------- New session modal (بدء جلسة جديدة) ----------
    @FindBy(xpath = "//div[@role='dialog']//label[normalize-space()='اختر الفرع']/following::select[1]") WebElement branchSelect;
    @FindBy(xpath = "//div[@role='dialog']//label[normalize-space()='اختر الطاولة']/following::select[1]") WebElement tableSelect;
    @FindBy(xpath = "//div[@role='dialog']//label[normalize-space()='العميل']/following::div[contains(@class,'cursor-pointer')][1]") WebElement customerDropdown;
    @FindBy(xpath = "//div[@role='dialog']//input[@placeholder='بحث...']") WebElement customerSearchInput;
    @FindBy(xpath = "//div[@role='dialog']//ul/li[1]") WebElement firstCustomerOption;
    @FindBy(xpath = "//div[@role='dialog']//input[@placeholder='مثال: زائر 1']") WebElement guestNameInput;
    @FindBy(xpath = "//div[@role='dialog']//button[normalize-space()='بدء الجلسة']") WebElement startSessionButton;
    @FindBy(xpath = "//div[@role='dialog']//button[normalize-space()='إلغاء']") WebElement cancelModalButton;
    @FindBy(xpath = "//div[@role='dialog']//button[@aria-label='إغلاق']") WebElement closeModalButton;

    // ---------- Session details page ----------
    @FindBy(xpath = "//button[@aria-label='رجوع']") WebElement backButton;
    @FindBy(xpath = "//button[normalize-space()='طباعة إيصال 80mm']") WebElement printReceiptButton;

    // ---------- Open session: menu (قائمة الكافيه والمشروبات) ----------
    @FindBy(xpath = "//main//button[normalize-space()='نقل طاولة']") WebElement transferTableButton;
    @FindBy(xpath = "//main//button[normalize-space()='تحصيل وإنهاء الجلسة']") WebElement payAndCloseHeaderButton;
    @FindBy(xpath = "//main//input[@placeholder='ابحث عن مشروب أو صنف...']") WebElement menuSearchInput;
    @FindBy(xpath = "//main//button[normalize-space()='الكل']") WebElement categoryAllButton;
    @FindBy(xpath = "//main//button[normalize-space()='مشروبات ساخنة']") WebElement categoryHotButton;
    @FindBy(xpath = "//main//button[normalize-space()='مشروبات باردة']") WebElement categoryColdButton;
    @FindBy(xpath = "//main//button[normalize-space()='مأكولات']") WebElement categoryFoodButton;
    @FindBy(xpath = "//main//button[normalize-space()='حلويات']") WebElement categorySweetsButton;
    @FindBy(xpath = "//main//button[normalize-space()='تسالي']") WebElement categorySnacksButton;

    // ---------- Open session: invoice ledger (دفتر الفاتورة), shown once an item is added ----------
    @FindBy(xpath = "(//main//button[@aria-label='زيادة الكمية'])[1]") WebElement increaseQuantityButton;
    @FindBy(xpath = "(//main//button[@aria-label='إنقاص الكمية'])[1]") WebElement decreaseQuantityButton;
    @FindBy(xpath = "(//main//button[@title='استرداد'])[1]") WebElement refundItemButton;
    @FindBy(xpath = "(//main//button[@title='حذف'])[1]") WebElement deleteItemButton;
    @FindBy(xpath = "//main//button[normalize-space()='تحصيل الفاتورة وإنهاء الجلسة']") WebElement payInvoiceButton;

    // ---------- Delete item modal (حذف صنف من الفاتورة) ----------
    @FindBy(xpath = "//div[@role='dialog']//button[normalize-space()='حذف الصنف']") WebElement confirmDeleteItemButton;

    // ---------- Transfer table modal (نقل الجلسة لطاولة أخرى) ----------
    @FindBy(xpath = "//div[@role='dialog']//button[normalize-space()='تأكيد نقل الطاولة']") WebElement confirmTransferButton;

    // ---------- Payment modal (إغلاق الفاتورة وتحصيل الدفع) ----------
    @FindBy(xpath = "//div[@role='dialog']//button[normalize-space()='نقدي (كاش)']") WebElement payCashButton;
    @FindBy(xpath = "//div[@role='dialog']//button[normalize-space()='بطاقة بنكية']") WebElement payCardButton;
    @FindBy(xpath = "//div[@role='dialog']//button[normalize-space()='محفظة إلكترونية']") WebElement payWalletButton;
    @FindBy(xpath = "//div[@role='dialog']//button[normalize-space()='إنستاباي']") WebElement payInstapayButton;
    @FindBy(xpath = "//div[@role='dialog']//button[normalize-space()='بدون خصم']") WebElement noDiscountButton;
    @FindBy(xpath = "//div[@role='dialog']//button[normalize-space()='مبلغ ثابت ($)']") WebElement fixedDiscountButton;
    @FindBy(xpath = "//div[@role='dialog']//button[normalize-space()='نسبة مئوية (%)']") WebElement percentDiscountButton;
    @FindBy(xpath = "//div[@role='dialog']//input[@type='number']") WebElement discountInput;
    @FindBy(xpath = "//div[@role='dialog']//button[normalize-space()='تأكيد التحصيل وإنهاء الجلسة']") WebElement confirmPaymentButton;

    // ================= Tabs and search =================
    public void showOpenSessions() { click(openSessionsTab); }
    public void showClosedSessions() { click(closedSessionsTab); }
    public void search(String text) { type(searchInput, text); }

    // ================= Table =================
    public void openFirstSession() { click(firstRow); }

    // ================= Pagination =================
    public void goToPreviousPage() { click(previousPageButton); }
    public void goToNextPage() { click(nextPageButton); }
    public void goToPage1() { click(page1Button); }
    public void goToPage2() { click(page2Button); }
    public void goToPage3() { click(page3Button); }

    // ================= New session =================
    public void clickNewSession() { click(newSessionButton); }
    /**
     * The branch list is fetched after the dialog opens, so for a moment the select holds only its
     * placeholder. Waiting for the element to be visible is not enough: selecting then throws
     * "Cannot locate option with text: <branch>". This waits until the options are really there and
     * matches the name with surrounding spaces trimmed, so a stray space in the label cannot break it.
     */
    public void selectBranch(String branchName) {
        wait.until(org.openqa.selenium.support.ui.ExpectedConditions.visibilityOf(branchSelect));
        String wanted = branchName.trim();
        long deadline = System.currentTimeMillis() + 10_000;
        List<String> seen = new ArrayList<>();
        do {
            seen.clear();
            Select select = new Select(branchSelect);
            for (WebElement option : select.getOptions()) {
                String text = option.getText().trim();
                if (text.isEmpty()) {
                    continue;
                }
                seen.add(text);
                if (text.equals(wanted)) {
                    select.selectByVisibleText(option.getText());
                    return;
                }
            }
            pause(200);
        } while (System.currentTimeMillis() < deadline);
        throw new org.openqa.selenium.NoSuchElementException(
                "Branch '" + branchName + "' is not offered in the new-session dialog. Options were: " + seen);
    }

    private void pause(long millis) {
        try {
            Thread.sleep(millis);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
    /**
     * Picks a table by its NUMBER, not by a hardcoded label.
     *
     * The app builds each option text itself ("3 (سعة: 2)", or "2 — الصالة (سعة: 4)" when the table
     * has a zone) and leaves occupied tables out of the list, so matching a fixed string like
     * "2 (سعة: 2)" breaks as soon as the wording, the zone or the capacity changes. Instead this
     * takes the option whose NAME part carries the wanted number as a whole token, so "2",
     * "طاولة 2", "طاولة: ٢" and "2 (سعة: 2)" all resolve to table 2. The capacity is cut off first:
     * "3 (سعة: 2)" must never be read as table 2.
     *
     * Occupied tables are not offered at all, so a busy table number must not fail the run: when the
     * wanted table is not in the list, the first free table is used and the swap is logged. What the
     * test needs is a session on a table, not that one particular table happens to be free.
     */
    public void selectTable(String tableText) {
        wait.until(org.openqa.selenium.support.ui.ExpectedConditions.visibilityOf(tableSelect));
        String wanted = firstNumber(tableText);
        if (wanted == null) {
            // nothing numeric to match on: fall back to the exact visible text
            new Select(tableSelect).selectByVisibleText(tableText);
            return;
        }
        Select select = new Select(tableSelect);
        List<WebElement> options = select.getOptions();
        List<String> seen = new ArrayList<>();
        int firstFree = -1;
        String firstFreeNumber = null;
        for (int i = 0; i < options.size(); i++) {
            String text = options.get(i).getText().trim();
            if (text.isEmpty()) {
                continue;
            }
            seen.add(text);
            String number = tableNumberIn(text);
            if (wanted.equals(number)) {
                select.selectByIndex(i);
                return;
            }
            // The list only holds free tables, so the first real option is a free one.
            if (firstFree < 0 && number != null) {
                firstFree = i;
                firstFreeNumber = number;
            }
        }
        if (firstFree >= 0) {
            // A table being busy is not a test failure: the test needs a session on SOME table, not
            // on one particular number, so take the first free one and say which.
            System.out.println("[sessions] table " + wanted + " is not free, using table " + firstFreeNumber);
            select.selectByIndex(firstFree);
            return;
        }
        throw new org.openqa.selenium.NoSuchElementException(
                "No free table in the new-session dialog, so no session can be opened. Options were: " + seen);
    }

    /** The number in "2 (سعة: 2)" / "طاولة: ٢" / "2" - Arabic-Indic digits are accepted. */
    private String firstNumber(String text) {
        for (String token : asciiDigits(text).split("[^0-9]+")) {
            if (!token.isEmpty()) {
                return token;
            }
        }
        return null;
    }

    /** The table's own number from an option text, ignoring the "(سعة: n)" capacity part. */
    private String tableNumberIn(String optionText) {
        String text = asciiDigits(optionText);
        int capacity = text.indexOf("سعة");
        if (capacity >= 0) {
            text = text.substring(0, capacity);
        }
        int paren = text.indexOf('(');
        if (paren >= 0) {
            text = text.substring(0, paren);
        }
        for (String token : text.split("[^0-9]+")) {
            if (!token.isEmpty()) {
                return token;
            }
        }
        return null;
    }

    /** ٠١٢٣٤٥٦٧٨٩ and ۰۱۲۳۴۵۶۷۸۹ -> 0123456789, so a number matches whichever digits the page uses. */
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
    /**
     * Picks the first branch in the new-session dialog that actually has a free table, and leaves it
     * selected. A workspace can hold a branch whose only table is busy, or a branch with no tables at
     * all, so taking the first branch outright would fail on a day that branch is full.
     */
    public void selectBranchWithFreeTable() {
        wait.until(org.openqa.selenium.support.ui.ExpectedConditions.visibilityOf(branchSelect));
        long deadline = System.currentTimeMillis() + 10_000;
        do {
            if (new Select(branchSelect).getOptions().size() > 1) {
                break;
            }
            pause(200);
        } while (System.currentTimeMillis() < deadline);

        Select select = new Select(branchSelect);
        List<WebElement> branches = select.getOptions();
        List<String> seen = new ArrayList<>();
        for (int i = 0; i < branches.size(); i++) {
            String value = branches.get(i).getAttribute("value");
            String text = branches.get(i).getText().trim();
            if (value == null || value.isEmpty()) {
                continue;
            }
            seen.add(text);
            select.selectByIndex(i);
            if (hasFreeTableOption()) {
                return;
            }
        }
        throw new org.openqa.selenium.NoSuchElementException(
                "No branch in the new-session dialog has a free table, so no session can be opened."
                        + " Branches offered: " + seen);
    }

    /**
     * Picks the first free table the dialog offers. The option text is built by the app and is not
     * always a number ("طاولة 2 — الصالة الداخلية (سعة: 4)" in one workspace, "Secondary (سعة: 2)" in
     * another), so the table is taken by position: occupied tables are left out of the list, which
     * makes every real option a free one.
     */
    public void selectFirstFreeTable() {
        wait.until(org.openqa.selenium.support.ui.ExpectedConditions.visibilityOf(tableSelect));
        long deadline = System.currentTimeMillis() + 10_000;
        do {
            Select select = new Select(tableSelect);
            List<WebElement> options = select.getOptions();
            for (int i = 0; i < options.size(); i++) {
                String value = options.get(i).getAttribute("value");
                if (value != null && !value.isEmpty()) {
                    select.selectByIndex(i);
                    return;
                }
            }
            pause(200);
        } while (System.currentTimeMillis() < deadline);
        throw new org.openqa.selenium.NoSuchElementException(
                "No free table is offered for this branch, so no session can be opened");
    }

    /** True when the table select has loaded and offers a real table. The select only exists after a
     *  branch is chosen, and its options arrive a moment later. */
    private boolean hasFreeTableOption() {
        long deadline = System.currentTimeMillis() + 3_000;
        do {
            try {
                for (WebElement option : new Select(tableSelect).getOptions()) {
                    String value = option.getAttribute("value");
                    if (value != null && !value.isEmpty()) {
                        return true;
                    }
                }
            } catch (RuntimeException notThereYet) {
                // the table select is only rendered once a branch is chosen
            }
            pause(200);
        } while (System.currentTimeMillis() < deadline);
        return false;
    }

    /**
     * Picks one customer in the new-session dialog: opens the picker, searches for the customer, and
     * clicks the row that really carries that name. The list is filtered as the box is typed in, so
     * the row is matched on the name instead of taking whatever happens to be first.
     */
    public void selectCustomer(String search, String customerName) {
        openCustomerDropdown();
        searchCustomer(search);
        click(org.openqa.selenium.By.xpath(
                "//div[@role='dialog']//ul/li[.//span[contains(normalize-space(),'" + customerName + "')]]"));
    }

    public void openCustomerDropdown() { click(customerDropdown); }
    public void searchCustomer(String text) { type(customerSearchInput, text); }
    public void selectFirstCustomer() { click(firstCustomerOption); }
    public void enterGuestName(String name) { type(guestNameInput, name); }
    public void startSession() { click(startSessionButton); }
    public void cancelModal() { click(cancelModalButton); }
    public void closeModal() { click(closeModalButton); }

    // ================= Session details =================
    public void goBack() { click(backButton); }
    public void printReceipt() { click(printReceiptButton); }

    // ================= Open session: menu =================
    public void searchMenu(String text) { type(menuSearchInput, text); }
    public void filterAll() { click(categoryAllButton); }
    public void filterHot() { click(categoryHotButton); }
    public void filterCold() { click(categoryColdButton); }
    public void filterFood() { click(categoryFoodButton); }
    public void filterSweets() { click(categorySweetsButton); }
    public void filterSnacks() { click(categorySnacksButton); }
    public void addItem(String itemName) {
        // the menu grid is filled after the session page loads, so wait for the tile itself
        org.openqa.selenium.By tile = org.openqa.selenium.By.xpath(
                "//main//button[contains(@class,'group relative') and contains(.,'" + itemName + "')]");
        click(tile);
    }

    // ================= Open session: invoice ledger =================
    // The ledger is rebuilt after every change, so these click through a locator and re-find the row
    // instead of clicking a node that may already be gone.
    public void increaseQuantity(String itemName) { click(org.openqa.selenium.By.xpath(invoiceLine(itemName) + "//button[@aria-label='زيادة الكمية']")); }
    public void decreaseQuantity(String itemName) { click(org.openqa.selenium.By.xpath(invoiceLine(itemName) + "//button[@aria-label='إنقاص الكمية']")); }
    public void refundItem(String itemName) { click(org.openqa.selenium.By.xpath(invoiceLine(itemName) + "//button[@title='استرداد']")); }
    public void deleteItem(String itemName) { click(org.openqa.selenium.By.xpath(invoiceLine(itemName) + "//button[@title='حذف']")); }
    public void confirmDeleteItem() { click(confirmDeleteItemButton); }

    /** True once no dialog is on screen any more, polling for up to the given number of seconds. */
    public boolean waitForDialogToClose(long seconds) {
        long deadline = System.currentTimeMillis() + seconds * 1000L;
        do {
            if (driver.findElements(org.openqa.selenium.By.cssSelector("[role='dialog']")).isEmpty()) {
                return true;
            }
            pause(250);
        } while (System.currentTimeMillis() < deadline);
        return false;
    }

    /** What the open dialog says right now, so a finding can quote it instead of guessing. */
    public String getOpenDialogText() {
        java.util.List<WebElement> dialogs =
                driver.findElements(org.openqa.selenium.By.cssSelector("[role='dialog']"));
        return dialogs.isEmpty() ? "" : dialogs.get(0).getText();
    }

    /**
     * True once the item's line has left the ledger. The ledger is refetched after a change, so it
     * can still show the deleted line for a moment; polling here is what makes the check reliable.
     */
    public boolean waitForItemToLeaveLedger(String itemName, long seconds) {
        long deadline = System.currentTimeMillis() + seconds * 1000L;
        do {
            if (driver.findElements(org.openqa.selenium.By.xpath(invoiceLine(itemName))).isEmpty()) {
                return true;
            }
            pause(250);
        } while (System.currentTimeMillis() < deadline);
        return false;
    }

    // ================= Helpers =================
    private String invoiceLine(String itemName) { return "//main//div[contains(@class,'p-4') and contains(@class,'gap-3') and .//button[@title='حذف'] and .//*[normalize-space(text())='" + itemName + "']]"; }

    // ================= Open session: transfer table =================
    public void clickTransferTable() { click(transferTableButton); }
    public void selectTransferTable(String tableNumber) {
        // each option in the dialog is labelled "طاولة N" (the current table also carries a second
        // span "الطاولة الحالية"), so match the full label and accept a bare number too,
        // the same way tableCard() reads the dashboard
        String label = "طاولة " + tableNumber;
        org.openqa.selenium.By option = org.openqa.selenium.By.xpath(
                "//div[@role='dialog']//button[.//span[normalize-space()='" + tableNumber
                        + "' or normalize-space()='" + label + "']]");
        wait.until(org.openqa.selenium.support.ui.ExpectedConditions.elementToBeClickable(option));
        click(driver.findElement(option));
    }
    public void confirmTransfer() { click(confirmTransferButton); }

    // ================= Open session: payment =================
    public void clickPayAndCloseHeader() { click(payAndCloseHeaderButton); }
    public void clickPayInvoice() { click(payInvoiceButton); }
    public void payCash() { click(payCashButton); }
    public void payCard() { click(payCardButton); }
    public void payWallet() { click(payWalletButton); }
    public void payInstapay() { click(payInstapayButton); }
    public void chooseNoDiscount() { click(noDiscountButton); }
    public void chooseFixedDiscount() { click(fixedDiscountButton); }
    public void choosePercentDiscount() { click(percentDiscountButton); }
    public void enterDiscount(String value) { type(discountInput, value); }
    public void confirmPayment() { click(confirmPaymentButton); }
// ================= Session state =================
    /**
     * The app is a single-page app: after driver.get() the page is an empty shell until React
     * paints it, so the status badge has to be waited for before it is read.
     */
    private void waitForSessionPage() {
        wait.until(ExpectedConditions.presenceOfElementLocated(By.xpath(
                "//*[normalize-space()='مفتوحة' or normalize-space()='مغلقة']")));
    }

    public boolean isSessionClosed() {
        waitForSessionPage();
        return !driver.findElements(By.xpath("//*[normalize-space()='مغلقة']")).isEmpty();
    }

    public boolean isSessionOpen() {
        waitForSessionPage();
        return !driver.findElements(By.xpath("//*[normalize-space()='مفتوحة']")).isEmpty();
    }

    /**
     * True while the session is still open. The header's pay button only exists on an open session,
     * so it is the reliable signal: the badge on an open session reads "مفتوحة الآن", which the
     * exact-text match in isSessionOpen() does not see.
     */
    public boolean isSessionStillOpen() {
        return !driver.findElements(By.xpath("//main//button[normalize-space()='تحصيل وإنهاء الجلسة']")).isEmpty();
    }

    /**
     * True once the session page has painted the customer it belongs to. The URL changes before the
     * page renders, so reading the heading straight after the session opens can still show the shell.
     */
    public boolean showsCustomer(String customerName) {
        By onPage = By.xpath("//main//*[normalize-space()='" + customerName + "']");
        long deadline = System.currentTimeMillis() + 10_000;
        do {
            if (!driver.findElements(onPage).isEmpty()) {
                return true;
            }
            try { Thread.sleep(200); } catch (InterruptedException e) { Thread.currentThread().interrupt(); }
        } while (System.currentTimeMillis() < deadline);
        return false;
    }

    public String getPageHeading() {
        return driver.findElement(By.cssSelector("main")).getText();
    }

    // ================= Payment modal =================
    public String getModalText() {
        wait.until(ExpectedConditions.visibilityOfElementLocated(By.cssSelector("[role='dialog']")));
        return driver.findElement(By.cssSelector("[role='dialog'] .fi-modal-body")).getText();
    }

    /**
     * Reads "الإجمالي المستحق" from the payment modal, e.g. "82.5 $".
     */
    public double getTotalDue() {
        String body = getModalText();
        String[] lines = body.split("\\R");
        for (int i = 0; i < lines.length; i++) {
            if (lines[i].contains("الإجمالي المستحق")) {
                double fromSameLine = firstNumberValue(lines[i]);
                if (!Double.isNaN(fromSameLine)) {
                    return fromSameLine;
                }
                if (i + 1 < lines.length) {
                    return firstNumberValue(lines[i + 1]);
                }
            }
        }
        throw new IllegalStateException("Could not read الإجمالي المستحق from the payment modal. Modal text was:\n" + body);
    }

    private double firstNumberValue(String line) {
        java.util.regex.Matcher matcher = java.util.regex.Pattern
                .compile("(\\d+(?:\\.\\d+)?)").matcher(line);
        if (matcher.find()) {
            return Double.parseDouble(matcher.group(1));
        }
        return Double.NaN;
    }

    // ================= Ledger =================
    public boolean isItemInLedger(String itemName) {
        return !driver.findElements(By.xpath(invoiceLine(itemName))).isEmpty();
    }

    // ================= Shift guard (no active shift) =================
    // The app refuses to start a session for an employee who has not opened a shift: the dialog
    // shows the warning below and keeps its start button disabled.
    private final By shiftGuardWarning =
            By.xpath("//div[@role='dialog']//*[contains(normalize-space(),'لا توجد وردية نشطة')]");
    private final By startSessionButtonLocator =
            By.xpath("//div[@role='dialog']//button[normalize-space()='بدء الجلسة']");

    public boolean isShiftGuardWarningShown() {
        wait.until(ExpectedConditions.visibilityOfElementLocated(By.cssSelector("[role='dialog']")));
        long deadline = System.currentTimeMillis() + 10_000;
        do {
            if (!driver.findElements(shiftGuardWarning).isEmpty()) {
                return true;
            }
            pause(200);
        } while (System.currentTimeMillis() < deadline);
        return false;
    }

    /** The dialog's start button is disabled while the employee has no shift. */
    public boolean isStartSessionButtonDisabled() {
        List<WebElement> buttons = driver.findElements(startSessionButtonLocator);
        if (buttons.isEmpty()) {
            throw new IllegalStateException("The new-session dialog has no 'بدء الجلسة' button. Dialog text:\n"
                    + getNewSessionDialogText());
        }
        WebElement button = buttons.get(0);
        String ariaDisabled = button.getAttribute("aria-disabled");
        String disabled = button.getAttribute("disabled");
        return !button.isEnabled() || "true".equals(ariaDisabled) || disabled != null;
    }

    /** Everything the new-session dialog says right now, so a failing assertion can quote it. */
    public String getNewSessionDialogText() {
        wait.until(ExpectedConditions.visibilityOfElementLocated(By.cssSelector("[role='dialog']")));
        return driver.findElement(By.cssSelector("[role='dialog']")).getText();
    }
}
