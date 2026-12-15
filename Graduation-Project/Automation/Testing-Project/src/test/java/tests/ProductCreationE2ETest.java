package tests;

import listeners.ExtentReportListener;
import org.testng.Assert;
import org.testng.annotations.Listeners;
import org.testng.annotations.Test;
import pages.LayoutPage;
import pages.ProductsPage;

/**
 * Scenario - the admin adds a new product and it shows up in the products list with its price.
 *
 * The admin opens the products page, adds "موخيتو" with a price of 40 and 10 in stock, finds it in
 * the table with the same price and stock, and then deletes it again so the workspace is exactly
 * as it was before the run. The name carries the run's stamp, so the product this run creates can
 * never be confused with one an earlier run or a teammate left behind.
 */
@Listeners(ExtentReportListener.class)
public class ProductCreationE2ETest extends BaseTest {

    private static final String ADMIN_EMAIL = "belal.ashor.3249@test.com";
    private static final String ADMIN_PASSWORD = "Belal@2026";

    private static final String PRODUCT_BASE_NAME = "موخيتو";
    private static final String PRODUCT_PRICE = "40";
    private static final String PRODUCT_QUANTITY = "10";
    private static final String PRODUCT_MINIMUM = "2";
    private static final String PRODUCT_CATEGORY = "تسالي";
    private static final String PRODUCT_UNIT = "قطعة";

    @Test
    public void adminAddsAProductAndItAppearsInTheList() {

        String suffix = String.valueOf(System.currentTimeMillis() % 1000000);
        String productName = PRODUCT_BASE_NAME + " " + suffix;

        LayoutPage layoutPage = new LayoutPage(driver);
        ProductsPage productsPage = new ProductsPage(driver);

        boolean productCreated = false;
        boolean productDeleted = false;

        try {
            step("1. Admin signs in");
            login(ADMIN_EMAIL, ADMIN_PASSWORD);
            Assert.assertFalse(isLoginErrorShown(), "Login was rejected for " + ADMIN_EMAIL);

            step("2. Add the product " + productName + " with a price of " + PRODUCT_PRICE);
            goTo("/products");
            productsPage.clickAddProduct();
            productsPage.enterName(productName);
            productsPage.enterPrice(PRODUCT_PRICE);
            productsPage.selectCategory(PRODUCT_CATEGORY);
            productsPage.enterQuantity(PRODUCT_QUANTITY);
            productsPage.enterMinimum(PRODUCT_MINIMUM);
            productsPage.selectUnit(PRODUCT_UNIT);
            productsPage.submitProduct();
            waitForToast("تم إضافة المنتج بنجاح");
            productCreated = true;

            step("3. The product is in the list with the price and stock it was given");
            Assert.assertTrue(productsPage.isProductListed(productName),
                    "The new product " + productName + " is not in the products list\n"
                            + productsPage.describeTable());
            String rowText = productsPage.getRowText(productName);
            Assert.assertTrue(rowText.contains(PRODUCT_PRICE),
                    "The row of " + productName + " does not show the price " + PRODUCT_PRICE
                            + ". Row text: " + rowText + "\n" + productsPage.describeTable());
            String[] stockAndMinimum = productsPage.getStockAndMinimum(productName);
            Assert.assertEquals(stockAndMinimum[0], PRODUCT_QUANTITY,
                    "The new product did not start at " + PRODUCT_QUANTITY + " in stock. Row text: " + rowText);

            step("4. Cleanup: delete the product this run created");
            productsPage.deleteProduct(productName);
            productDeleted = true;
            Assert.assertFalse(productsPage.isProductListed(productName),
                    "The product " + productName + " is still in the list after it was deleted\n"
                            + productsPage.describeTable());

            logout();
        } finally {
            cleanUpAfterFailure(productCreated, productDeleted, productName, productsPage);
        }
    }

    /**
     * Deletes the product this run created if the run broke before the happy path deleted it, so a
     * failed run does not leave a test product in the workspace. Best effort: logged, never thrown.
     */
    private void cleanUpAfterFailure(boolean productCreated, boolean productDeleted,
                                     String productName, ProductsPage productsPage) {
        if (!productCreated || productDeleted) {
            return;
        }
        try {
            clearLocalStorage();
            login(ADMIN_EMAIL, ADMIN_PASSWORD);
            goTo("/products");
            productsPage.deleteProduct(productName);
            System.out.println("[cleanup] deleted the product this run created: " + productName);
        } catch (RuntimeException e) {
            System.out.println("[cleanup] could not delete the product " + productName + ": " + e);
        }
    }
}
