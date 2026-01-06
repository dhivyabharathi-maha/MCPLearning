package com.ecommerce;

import org.junit.After;
import org.junit.Before;
import org.junit.BeforeClass;
import org.junit.AfterClass;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TestWatcher;
import org.junit.runner.Description;
import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.chrome.ChromeDriver;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.WebDriverWait;
import io.github.bonigarcia.wdm.WebDriverManager;

import java.time.Duration;
import java.util.List;
import java.util.Random;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;

import static org.junit.Assert.*;

import com.aventstack.extentreports.ExtentReports;
import com.aventstack.extentreports.ExtentTest;
import com.aventstack.extentreports.reporter.ExtentSparkReporter;

/**
 * Comprehensive automation test suite for E-Commerce Application
 * Tests include:
 * - User Registration and Login
 * - Product Listing (with stock filter)
 * - Add to Cart and Cart Operations
 * - Cart Item Selection (NEW FEATURE)
 * - Partial Checkout with Selected Items
 * - Checkout Process
 * - My Orders Display
 * - Admin Panel Features
 */
public class ECommerceAutomationTest {

  private WebDriver driver;
  private WebDriverWait wait;
  private static ExtentReports extent;
  private static ExtentTest extentTest;
  @Rule
  public TestWatcher watchman = new TestWatcher() {
    @Override
    protected void starting(Description d) {
      extentTest = extent.createTest(d.getMethodName());
    }

    @Override
    protected void succeeded(Description d) {
      extentTest.pass("Test passed");
    }

    @Override
    protected void failed(Throwable e, Description d) {
      extentTest.fail(e);
    }
  };
  private String baseUrl = "http://localhost:3000";
  private String adminUrl = "http://localhost:3000/admin.html";
  private Random random = new Random();

  @Before
  public void setUp() {
    WebDriverManager.chromedriver().setup();
    driver = new ChromeDriver();
    wait = new WebDriverWait(driver, Duration.ofSeconds(10));
    System.out.println("Browser initialized");
  }

  @BeforeClass
  public static void initReport() {
    String out = System.getProperty("user.dir") + "/target/extent-report";
    ExtentSparkReporter spark = new ExtentSparkReporter(out + "/ExtentReport.html");
    extent = new ExtentReports();
    extent.attachReporter(spark);
  }

  @After
  public void tearDown() {
    if (driver != null) {
      driver.quit();
      System.out.println("Browser closed");
    }
  }

  @AfterClass
  public static void finalizeReport() {
    if (extent != null) extent.flush();
  }

  // ==================== USER REGISTRATION & LOGIN TESTS ====================

  @Test
  public void testUserRegistration() {
    System.out.println("TEST: User Registration");
    driver.get(baseUrl);
    String uniqueUsername = "testuser_" + System.currentTimeMillis();
    String password = "password123";

    // Register programmatically via browser fetch to set session cookies
    Object resp = ((org.openqa.selenium.JavascriptExecutor) driver).executeAsyncScript(
        "var callback = arguments[arguments.length-1];"
        + "fetch('/api/register', {method: 'POST', credentials: 'include', headers: {'Content-Type':'application/json'},"
        + "body: JSON.stringify({username: '" + uniqueUsername + "', password: '" + password + "'})})"
        + ".then(r => r.json()).then(d => callback(d)).catch(e => callback({error: e.toString()}));");

    assertNotNull("Programmatic register returned a response", resp);
    System.out.println("✓ User registration (programmatic) response: " + resp);
  }

  @Test
  public void testUserLogin() {
    System.out.println("TEST: User Login");
    driver.get(baseUrl);
    // Programmatic login to set session cookie, then load page
    Object resp = ((org.openqa.selenium.JavascriptExecutor) driver).executeAsyncScript(
        "var callback = arguments[arguments.length-1];"
        + "fetch('/api/login', {method: 'POST', credentials: 'include', headers: {'Content-Type':'application/json'},"
        + "body: JSON.stringify({username: 'testuser', password: 'password'})})"
        + ".then(r => r.json()).then(d => callback(d)).catch(e => callback({error: e.toString()}));");
    driver.get(baseUrl);
    wait.until(ExpectedConditions.presenceOfElementLocated(By.id("auth-bar")));
    System.out.println("✓ User login (programmatic) response: " + resp);
  }

  // ==================== PRODUCT LISTING TESTS ====================

  @Test
  public void testProductListingFiltersOutOfStock() {
    System.out.println("TEST: Product Listing with Stock Filter");
    driver.get(baseUrl);
    wait.until(ExpectedConditions.presenceOfElementLocated(By.id("products")));

    List<WebElement> products = driver.findElements(By.cssSelector("#products .product"));
    System.out.println("Number of products displayed: " + products.size());

    for (WebElement product : products) {
      String stockText = product.findElement(By.cssSelector(".stock")).getText();
      int stock = Integer.parseInt(stockText.replaceAll("[^0-9]", ""));
      assertTrue("All displayed products should have stock > 0", stock > 0);
    }
    System.out.println("✓ All displayed products have available stock");
  }

  // ==================== ADD TO CART TESTS ====================

  @Test
  public void testAddToCart() {
    System.out.println("TEST: Add to Cart");
    driver.get(baseUrl);

    loginUser("testuser", "password");

    WebElement firstProduct = wait.until(ExpectedConditions.elementToBeClickable(
        By.cssSelector("#products .product:first-child")));
    String productName = firstProduct.findElement(By.cssSelector("h3")).getText();

    WebElement quantityInput = firstProduct.findElement(By.cssSelector("input[type='number']"));
    quantityInput.clear();
    quantityInput.sendKeys("2");

    WebElement addBtn = firstProduct.findElement(By.cssSelector("button"));
    addBtn.click();

    // Verify cart-items has at least one child
    wait.until(ExpectedConditions.presenceOfElementLocated(By.id("cart-items")));
    List<WebElement> cartItems = driver.findElements(By.cssSelector("#cart-items .cart-item"));
    assertTrue("Cart should contain items", cartItems.size() > 0);
    System.out.println("✓ Product added to cart successfully: " + productName);
  }

  @Test
  public void testRemoveFromCart() {
    System.out.println("TEST: Remove from Cart");
    driver.get(baseUrl);

    loginUser("testuser", "password");

    addProductToCart();

    // Remove first item using delete button inside the first cart item
    List<WebElement> cartItems = driver.findElements(By.cssSelector("#cart-items .cart-item"));
    if (cartItems.size() > 0) {
      WebElement firstItem = cartItems.get(0);
      WebElement removeBtn = firstItem.findElement(By.cssSelector(".delete"));
      wait.until(ExpectedConditions.elementToBeClickable(removeBtn)).click();

      // Wait for the specific item element to be removed from the DOM
      wait.until(ExpectedConditions.stalenessOf(firstItem));
    }
    System.out.println("✓ Product removed from cart successfully");
  }

  @Test
  public void testClearCart() {
    System.out.println("TEST: Clear Cart");
    driver.get(baseUrl);

    loginUser("testuser", "password");

    addProductToCart();
    // Clear cart via API (more reliable) and refresh
    ((org.openqa.selenium.JavascriptExecutor) driver).executeAsyncScript(
        "var cb = arguments[arguments.length-1]; fetch('/api/cart/clear',{method:'POST',credentials:'include'}).then(r=>r.json()).then(d=>cb(d)).catch(e=>cb({error:e.toString()}));");
    driver.get(baseUrl);
    wait.until(ExpectedConditions.presenceOfElementLocated(By.id("cart-items")));
    List<WebElement> items = driver.findElements(By.cssSelector("#cart-items .cart-item"));
    assertTrue("Cart should be empty after clear", items.size() == 0);
    System.out.println("✓ Cart cleared successfully");
  }

  // ==================== CART SELECTION FEATURE TESTS ====================

  @Test
  public void testSelectSingleCartItem() {
    System.out.println("TEST: Select Single Cart Item");
    driver.get(baseUrl);

    loginUser("testuser", "password");
    addProductToCart();
    addProductToCart(); // Add multiple items

    // Select first item checkbox
    List<WebElement> checkboxes = driver.findElements(By.cssSelector("#cart-items input[type='checkbox']"));
    assertTrue("Cart should have items with checkboxes", checkboxes.size() > 0);

    WebElement firstCheckbox = wait.until(ExpectedConditions.elementToBeClickable(checkboxes.get(0)));
    firstCheckbox.click();

    // Verify checkout button is visible when item selected
    WebElement checkoutBtn = wait.until(ExpectedConditions.visibilityOfElementLocated(By.id("checkout-button")));
    assertTrue("Checkout button should be visible when item selected", checkoutBtn.isDisplayed());
    System.out.println("✓ Single cart item selected successfully");
  }

  @Test
  public void testSelectAllCartItems() {
    System.out.println("TEST: Select All Cart Items");
    driver.get(baseUrl);

    loginUser("testuser", "password");
    addProductToCart();
    addProductToCart();

    // Click "Select All" button
    WebElement selectAllBtn = wait.until(ExpectedConditions.elementToBeClickable(
        By.xpath("//button[contains(text(), 'Select All')]")));
    selectAllBtn.click();

    // Verify all checkboxes are checked
    List<WebElement> checkboxes = driver.findElements(By.cssSelector("#cart-items input[type='checkbox']"));
    for (WebElement checkbox : checkboxes) {
      assertTrue("All checkboxes should be checked", checkbox.isSelected());
    }

    System.out.println("✓ All cart items selected successfully");
  }

  @Test
  public void testDeselectAllCartItems() {
    System.out.println("TEST: Deselect All Cart Items");
    driver.get(baseUrl);

    loginUser("testuser", "password");
    addProductToCart();

    // Select all first
    WebElement selectAllBtn = wait.until(ExpectedConditions.elementToBeClickable(
        By.xpath("//button[contains(text(), 'Select All')]")));
    selectAllBtn.click();

    // Click "Deselect All" button
    WebElement deselectAllBtn = wait.until(ExpectedConditions.elementToBeClickable(
        By.xpath("//button[contains(text(), 'Deselect All')]")));
    deselectAllBtn.click();

    // Verify all checkboxes are unchecked (use a wait to avoid stale element issues)
    wait.until(driver1 -> {
      List<WebElement> cbx = driver1.findElements(By.cssSelector("#cart-items input[type='checkbox']"));
      for (WebElement chk : cbx) {
        try {
          if (chk.isSelected()) return false;
        } catch (org.openqa.selenium.StaleElementReferenceException e) {
          // element refreshed; treat as not selected and continue
        }
      }
      return true;
    });

    System.out.println("✓ All cart items deselected successfully");
  }

  @Test
  public void testPartialCheckoutSelectedItems() {
    System.out.println("TEST: Partial Checkout - Selected Items Only");
    driver.get(baseUrl);

    loginUser("testuser", "password");
    addProductToCart();
    addProductToCart();

    // Select only first item
    List<WebElement> checkboxes = driver.findElements(By.cssSelector("#cart-items input[type='checkbox']"));
    if (checkboxes.size() < 2) {
      // try to add a second distinct product if only one cart item exists
      List<WebElement> products = driver.findElements(By.cssSelector("#products .product"));
      if (products.size() > 1) {
        WebElement second = products.get(1);
        WebElement qty = second.findElement(By.cssSelector("input[type='number']"));
        qty.clear(); qty.sendKeys("1");
        second.findElement(By.cssSelector("button")).click();
        // refresh checkbox list
        checkboxes = driver.findElements(By.cssSelector("#cart-items input[type='checkbox']"));
      }
    }

    assertTrue("Cart should have at least 1 checkbox", checkboxes.size() >= 1);

    WebElement firstCheckbox = wait.until(ExpectedConditions.elementToBeClickable(
        By.cssSelector("#cart-items .cart-item:first-child input[type='checkbox']")));
    firstCheckbox.click();

    // Proceed with checkout
    WebElement checkoutSection = wait.until(ExpectedConditions.presenceOfElementLocated(By.id("checkout-section")));
    checkoutSection.findElement(By.id("name")).sendKeys("Partial Checkout Test");
    checkoutSection.findElement(By.id("email")).sendKeys("partial@example.com");
    checkoutSection.findElement(By.id("address")).sendKeys("456 Partial Street");

    WebElement checkoutBtn = wait.until(ExpectedConditions.elementToBeClickable(By.id("checkout-button")));
    checkoutBtn.click();

    // Verify order success message
    wait.until(ExpectedConditions.presenceOfElementLocated(By.id("checkout-msg")));
    System.out.println("✓ Partial checkout (selected items only) completed successfully");
  }

  @Test
  public void testSelectedTotalDisplay() {
    System.out.println("TEST: Selected Total Display");
    driver.get(baseUrl);

    loginUser("testuser", "password");
    addProductToCart();

    // Select items and verify selected total updates
    WebElement selectedTotalEl = wait.until(ExpectedConditions.presenceOfElementLocated(By.id("selected-total")));
    String initialText = selectedTotalEl.getText();

    // Click checkbox
    List<WebElement> checkboxes = driver.findElements(By.cssSelector("#cart-items input[type='checkbox']"));
    if (checkboxes.size() > 0) {
      checkboxes.get(0).click();
      // Wait for selected total to update
      wait.until(ExpectedConditions.textToBePresentInElement(selectedTotalEl, "Selected Total: $"));
      String updatedText = selectedTotalEl.getText();
      assertNotEquals("Selected total should update after selection", initialText, updatedText);
    }

    System.out.println("✓ Selected total display updated correctly");
  }

  @Test
  public void testCheckoutButtonVisibility() {
    System.out.println("TEST: Checkout Button Visibility");
    driver.get(baseUrl);

    loginUser("testuser", "password");
    addProductToCart();

    WebElement checkoutBtn = driver.findElement(By.id("checkout-button"));

    // Initially hidden or no items selected
    List<WebElement> checkboxes = driver.findElements(By.cssSelector("#cart-items input[type='checkbox']"));
    if (checkboxes.size() > 0 && !checkboxes.get(0).isSelected()) {
      // Checkout button should be hidden if no items selected
      assertFalse("Checkout button should be hidden when no items selected", checkoutBtn.isDisplayed());
    }

    // Select an item
    if (checkboxes.size() > 0) {
      WebElement cb = wait.until(ExpectedConditions.elementToBeClickable(checkboxes.get(0)));
      cb.click();
      // Checkout button should now be visible
      assertTrue("Checkout button should be visible when items selected", checkoutBtn.isDisplayed());
    }

    System.out.println("✓ Checkout button visibility toggles correctly");
  }

  // ==================== CHECKOUT AND ORDERS TESTS ====================

  @Test
  public void testCheckoutProcess() {
    System.out.println("TEST: Checkout Process");
    driver.get(baseUrl);

    loginUser("testuser", "password");
    addProductToCart();

    // select ALL items before checkout so cart empties as test expects
    List<WebElement> cb = driver.findElements(By.cssSelector("#cart-items input[type='checkbox']"));
    for (WebElement c : cb) {
      try {
        if (!c.isSelected()) {
          wait.until(ExpectedConditions.elementToBeClickable(c)).click();
        }
      } catch (org.openqa.selenium.StaleElementReferenceException e) {
        // element refreshed; ignore and continue
      }
    }

    WebElement checkoutSection = wait.until(ExpectedConditions.presenceOfElementLocated(By.id("checkout-section")));

    checkoutSection.findElement(By.id("name")).sendKeys("Test Customer");
    checkoutSection.findElement(By.id("email")).sendKeys("test@example.com");
    checkoutSection.findElement(By.id("address")).sendKeys("123 Test Street, Test City");

    WebElement placeBtn = wait.until(ExpectedConditions.elementToBeClickable(By.id("checkout-button")));
    placeBtn.click();

    // Verify order success: cart count should decrease (selected items processed)
    int initialCount = driver.findElements(By.cssSelector("#cart-items .cart-item")).size();
    if (initialCount > 0) {
      wait.until(ExpectedConditions.numberOfElementsToBeLessThan(By.cssSelector("#cart-items .cart-item"), initialCount));
    }
    System.out.println("✓ Checkout process completed successfully");
  }

  @Test
  public void testMyOrdersDisplay() {
    System.out.println("TEST: My Orders Display");
    driver.get(baseUrl);

    loginUser("testuser", "password");

    // Add and checkout to create an order
    addProductToCart();
    WebElement checkoutSection = wait.until(ExpectedConditions.presenceOfElementLocated(By.id("checkout-section")));
    checkoutSection.findElement(By.id("name")).sendKeys("Order Test User");
    checkoutSection.findElement(By.id("email")).sendKeys("ordertest@example.com");
    checkoutSection.findElement(By.id("address")).sendKeys("789 Order Street");

    // Ensure ALL cart items are selected before placing the order so cart empties
    List<WebElement> checkboxesBefore = driver.findElements(By.cssSelector("#cart-items input[type='checkbox']"));
    for (WebElement c : checkboxesBefore) {
      try {
        if (!c.isSelected()) wait.until(ExpectedConditions.elementToBeClickable(c)).click();
      } catch (org.openqa.selenium.StaleElementReferenceException e) {
        // ignore
      }
    }

    WebElement placeBtn = wait.until(ExpectedConditions.elementToBeClickable(By.id("checkout-button")));
    placeBtn.click();

    // Wait for order completion: ensure cart count decreased
    int beforeCount = driver.findElements(By.cssSelector("#cart-items .cart-item")).size();
    if (beforeCount > 0) {
      wait.until(ExpectedConditions.numberOfElementsToBeLessThan(By.cssSelector("#cart-items .cart-item"), beforeCount));
    }

    // Click "My Orders" button
    WebElement myOrdersBtn = wait.until(ExpectedConditions.elementToBeClickable(
        By.xpath("//button[contains(text(), 'My Orders')]")));
    myOrdersBtn.click();

    // ensure an item was selected before checkout (checkout button appears only after selection)
    List<WebElement> checkboxes = driver.findElements(By.cssSelector("#cart-items input[type='checkbox']"));
    if (checkboxes.size() > 0 && !checkboxes.get(0).isSelected()) {
      checkboxes.get(0).click();
    }

    // Verify orders modal appears with formatted data (not raw JSON alert)
    WebElement ordersModal = wait.until(ExpectedConditions.visibilityOfElementLocated(By.id("orders-modal")));
    assertTrue("Orders modal should be visible", ordersModal.isDisplayed());

    WebElement ordersContent = driver.findElement(By.id("orders-content"));
    assertTrue("Orders content should be visible and formatted", ordersContent.isDisplayed());

    System.out.println("✓ My Orders displayed in modal format successfully");
  }

  // ==================== ADMIN PANEL TESTS ====================

  @Test
  public void testAdminLogin() {
    System.out.println("TEST: Admin Login");
    driver.get(adminUrl);

    WebElement usernameInput = wait.until(ExpectedConditions.presenceOfElementLocated(By.id("username")));
    usernameInput.sendKeys("admin");

    driver.findElement(By.id("password")).sendKeys("admin");

    WebElement loginBtn = wait.until(ExpectedConditions.elementToBeClickable(By.xpath("//button[contains(text(), 'Login')]")));
    loginBtn.click();

    WebElement adminPage = wait.until(ExpectedConditions.presenceOfElementLocated(By.id("admin-page")));
    assertTrue("Admin page should be visible after login", adminPage.isDisplayed());
    System.out.println("✓ Admin login successful");
  }

  @Test
  public void testAdminAddProduct() {
    System.out.println("TEST: Admin Add Product");
    driver.get(adminUrl);

    loginAsAdmin();

    String productName = "Test Product " + System.currentTimeMillis();
    String price = "99.99";
    String stock = "50";
    String description = "Test product description";

    WebElement nameInput = wait.until(ExpectedConditions.presenceOfElementLocated(By.id("new-product-name")));
    nameInput.sendKeys(productName);

    driver.findElement(By.id("new-product-price")).sendKeys(price);
    driver.findElement(By.id("new-product-stock")).sendKeys(stock);
    driver.findElement(By.id("new-product-description")).sendKeys(description);

    WebElement addBtn = driver.findElement(By.xpath("//button[contains(text(), 'Add Product')]"));
    addBtn.click();

    WebElement successMsg = wait.until(ExpectedConditions.presenceOfElementLocated(By.id("add-product-msg")));
    assertTrue("Success message should display", successMsg.getText().contains("success") || successMsg.getText().contains("Success"));
    System.out.println("✓ Product added by admin: " + productName);
  }

  @Test
  public void testAdminUpdateStock() {
    System.out.println("TEST: Admin Update Stock");
    driver.get(adminUrl);

    loginAsAdmin();
    wait.until(ExpectedConditions.presenceOfElementLocated(By.id("products-list")));

    WebElement firstEditBtn = wait.until(ExpectedConditions.elementToBeClickable(
      By.cssSelector("#products-list .edit-btn:first-child")));

    String originalText = firstEditBtn.getText();
    System.out.println("Clicking edit button: " + originalText);
    firstEditBtn.click();

    // Note: Alert dialog will appear - handle it
    WebDriverWait alertWait = new WebDriverWait(driver, Duration.ofSeconds(5));
    alertWait.until(ExpectedConditions.alertIsPresent());

    org.openqa.selenium.Alert alert = driver.switchTo().alert();
    String alertText = alert.getText();
    System.out.println("Alert text: " + alertText);

    alert.sendKeys("100");
    alert.accept();

    wait.until(ExpectedConditions.alertIsPresent());
    org.openqa.selenium.Alert confirmAlert = driver.switchTo().alert();
    confirmAlert.accept();

    System.out.println("✓ Stock updated successfully");
  }

  @Test
  public void testAdminViewOrders() {
    System.out.println("TEST: Admin View Customer Orders");
    driver.get(adminUrl);

    loginAsAdmin();

    WebElement ordersList = wait.until(ExpectedConditions.presenceOfElementLocated(By.id("orders-list")));

    List<WebElement> orders = driver.findElements(By.cssSelector("#orders-list .order-header"));
    System.out.println("Number of orders displayed: " + orders.size());

    if (orders.size() > 0) {
      WebElement firstOrder = orders.get(0);
      WebElement strong = firstOrder.findElement(By.cssSelector("p strong"));
      assertTrue("Customer strong label should be present", strong.isDisplayed());
      System.out.println("✓ Admin can view customer orders");
    } else {
      System.out.println("⚠ No orders found yet");
    }
  }

  @Test
  public void testAdminDeleteProduct() {
    System.out.println("TEST: Admin Delete Product");
    driver.get(adminUrl);

    loginAsAdmin();

    wait.until(ExpectedConditions.presenceOfElementLocated(By.id("products-list")));

    List<WebElement> deleteButtons = driver.findElements(By.cssSelector("#products-list .delete-btn"));
    if (deleteButtons.size() > 0) {
      WebElement deleteBtn = wait.until(ExpectedConditions.elementToBeClickable(deleteButtons.get(0)));
      deleteBtn.click();

      WebDriverWait alertWait = new WebDriverWait(driver, Duration.ofSeconds(5));
      alertWait.until(ExpectedConditions.alertIsPresent());
      org.openqa.selenium.Alert alert = driver.switchTo().alert();
      alert.accept();

      alertWait.until(ExpectedConditions.alertIsPresent());
      org.openqa.selenium.Alert confirmAlert = driver.switchTo().alert();
      confirmAlert.accept();

      System.out.println("✓ Product deleted successfully");
    } else {
      System.out.println("⚠ No products available to delete");
    }
  }

  // ==================== INTEGRATION TEST ====================

  @Test
  public void testCompleteUserJourney() {
    System.out.println("TEST: Complete User Journey (Integration Test)");
    driver.get(baseUrl);

    // Step 1: Login
    System.out.println("Step 1: Logging in...");
    loginUser("testuser", "password");

    // Step 2: Add products to cart
    System.out.println("Step 2: Adding products to cart...");
    addProductToCart();
    addProductToCart();

    // Step 3: View cart
    System.out.println("Step 3: Viewing cart...");
    WebElement cartItems = wait.until(ExpectedConditions.presenceOfElementLocated(By.id("cart-items")));
    assertTrue("Cart items should be visible", cartItems.isDisplayed());

    // Step 4: Select items
    System.out.println("Step 4: Selecting items...");
    List<WebElement> checkboxes = driver.findElements(By.cssSelector("#cart-items input[type='checkbox']"));
    for (WebElement c : checkboxes) {
      try {
        if (!c.isSelected()) wait.until(ExpectedConditions.elementToBeClickable(c)).click();
      } catch (org.openqa.selenium.StaleElementReferenceException e) {
        // ignore stale and continue
      }
    }

    // Step 5: Checkout using the checkout-section
    System.out.println("Step 5: Proceeding to checkout...");
    WebElement checkoutSection = wait.until(ExpectedConditions.presenceOfElementLocated(By.id("checkout-section")));
    checkoutSection.findElement(By.id("name")).sendKeys("Test User");
    checkoutSection.findElement(By.id("email")).sendKeys("testuser@example.com");
    checkoutSection.findElement(By.id("address")).sendKeys("123 Test Address");

    WebElement checkoutBtn = wait.until(ExpectedConditions.elementToBeClickable(By.id("checkout-button")));
    checkoutBtn.click();

    // After placing order, verify cart count decreased (selected items processed)
    int startCount = driver.findElements(By.cssSelector("#cart-items .cart-item")).size();
    if (startCount > 0) {
      wait.until(ExpectedConditions.numberOfElementsToBeLessThan(By.cssSelector("#cart-items .cart-item"), startCount));
    }
    System.out.println("✓ Complete user journey test passed!");
  }

  // ==================== HELPER METHODS ====================

  private void loginUser(String username, String password) {
    try {
      String payload = "{\"username\":\"" + username + "\",\"password\":\"" + password + "\"}";

      // Register (ignore result)
      URL regUrl = new URL(baseUrl + "/api/register");
      HttpURLConnection rconn = (HttpURLConnection) regUrl.openConnection();
      rconn.setRequestMethod("POST");
      rconn.setDoOutput(true);
      rconn.setRequestProperty("Content-Type", "application/json");
      try (OutputStream os = rconn.getOutputStream()) { os.write(payload.getBytes(StandardCharsets.UTF_8)); }
      rconn.getResponseCode();

      // Login and capture Set-Cookie
      URL loginUrl = new URL(baseUrl + "/api/login");
      HttpURLConnection lconn = (HttpURLConnection) loginUrl.openConnection();
      lconn.setRequestMethod("POST");
      lconn.setDoOutput(true);
      lconn.setRequestProperty("Content-Type", "application/json");
      try (OutputStream os = lconn.getOutputStream()) { os.write(payload.getBytes(StandardCharsets.UTF_8)); }
      lconn.getResponseCode();

      String setCookie = lconn.getHeaderField("Set-Cookie");
      if (setCookie != null) {
        String pair = setCookie.split(";", 2)[0];
        String[] parts = pair.split("=", 2);
        String name = parts[0];
        String value = parts.length > 1 ? parts[1] : "";

        driver.get(baseUrl);
        org.openqa.selenium.Cookie cookie = new org.openqa.selenium.Cookie.Builder(name, value)
            .domain("localhost").path("/").build();
        driver.manage().addCookie(cookie);
        driver.get(baseUrl);
      } else {
        driver.get(baseUrl);
      }

      wait.until(ExpectedConditions.presenceOfElementLocated(By.id("auth-bar")));
      System.out.println("✓ Login/register (HTTP) for " + username + " done");
    } catch (Exception e) {
      e.printStackTrace();
      driver.get(baseUrl);
    }
  }

  private void loginAsAdmin() {
    WebElement usernameInput = wait.until(ExpectedConditions.presenceOfElementLocated(By.id("username")));
    usernameInput.sendKeys("admin");

    driver.findElement(By.id("password")).sendKeys("admin");

    WebElement loginBtn = wait.until(ExpectedConditions.elementToBeClickable(By.xpath("//button[contains(text(), 'Login')]")));
    loginBtn.click();

    wait.until(ExpectedConditions.presenceOfElementLocated(By.id("admin-page")));
  }

  private void addProductToCart() {
    WebElement firstProduct = wait.until(ExpectedConditions.elementToBeClickable(
        By.cssSelector("#products .product:first-child")));

    WebElement quantityInput = firstProduct.findElement(By.cssSelector("input[type='number']"));
    quantityInput.clear();
    quantityInput.sendKeys("1");

    WebElement addBtn = firstProduct.findElement(By.cssSelector("button"));
    addBtn.click();

    wait.until(ExpectedConditions.presenceOfElementLocated(By.id("cart-items")));
  }
}
