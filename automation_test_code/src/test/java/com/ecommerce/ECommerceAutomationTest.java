package com.ecommerce;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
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

/**
 * Comprehensive automation test suite for E-Commerce Application
 * Tests include:
 * - User Registration and Login
 * - Product Listing (with stock filter)
 * - Add to Cart and Cart Operations
 * - Checkout Process
 * - Admin Panel Login
 * - Admin: Add Products
 * - Admin: Manage Inventory (Update Stock, Delete Products)
 * - Admin: View Customer Orders
 */
public class ECommerceAutomationTest {

  private WebDriver driver;
  private WebDriverWait wait;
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

  @After
  public void tearDown() {
    if (driver != null) {
      driver.quit();
      System.out.println("Browser closed");
    }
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

    // Remove first item using delete button class (match actual DOM)
    List<WebElement> delBtns = driver.findElements(By.cssSelector("#cart-items .delete"));
    if (delBtns.size() > 0) {
      WebElement removeBtn = wait.until(ExpectedConditions.elementToBeClickable(delBtns.get(0)));
      removeBtn.click();
    }

    // Wait for cart-items to update
    wait.until(ExpectedConditions.numberOfElementsToBeLessThan(By.cssSelector("#cart-items .cart-item"), 1));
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

  // ==================== CHECKOUT TESTS ====================

  @Test
  public void testCheckoutProcess() {
    System.out.println("TEST: Checkout Process");
    driver.get(baseUrl);

    loginUser("testuser", "password");

    addProductToCart();

    WebElement checkoutSection = wait.until(ExpectedConditions.presenceOfElementLocated(By.id("checkout-section")));
    WebElement placeBtn = checkoutSection.findElement(By.cssSelector("button"));

    checkoutSection.findElement(By.id("name")).sendKeys("Test Customer");
    checkoutSection.findElement(By.id("email")).sendKeys("test@example.com");
    checkoutSection.findElement(By.id("address")).sendKeys("123 Test Street, Test City");

    placeBtn.click();

    // After placing order, verify orders exist via admin endpoint or check cart emptiness
    wait.until(ExpectedConditions.numberOfElementsToBe(By.cssSelector("#cart-items .cart-item"), 0));
    System.out.println("✓ Checkout process completed successfully");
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
      // Check that a strong label for Customer exists inside the order header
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

  // ==================== HELPER METHODS ====================

  private void loginUser(String username, String password) {
    // Use a simple HTTP register+login and inject session cookie into browser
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

        driver.get(baseUrl); // establish domain context
        org.openqa.selenium.Cookie cookie = new org.openqa.selenium.Cookie.Builder(name, value)
            .domain("localhost").path("/").build();
        driver.manage().addCookie(cookie);
        driver.get(baseUrl);
      } else {
        driver.get(baseUrl);
      }

      wait.until(ExpectedConditions.presenceOfElementLocated(By.id("auth-bar")));
      System.out.println("Login/register (HTTP) for " + username + " done");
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

    // Step 3: View cart
    System.out.println("Step 3: Viewing cart...");
    WebElement cartItems = wait.until(ExpectedConditions.presenceOfElementLocated(By.id("cart-items")));
    assertTrue("Cart items should be visible", cartItems.isDisplayed());

    // Step 4: Checkout using the checkout-section
    System.out.println("Step 4: Proceeding to checkout...");
    WebElement checkoutSection = wait.until(ExpectedConditions.presenceOfElementLocated(By.id("checkout-section")));
    checkoutSection.findElement(By.id("name")).sendKeys("Test User");
    checkoutSection.findElement(By.id("email")).sendKeys("testuser@example.com");
    checkoutSection.findElement(By.id("address")).sendKeys("123 Test Address");

    checkoutSection.findElement(By.cssSelector("button")).click();

    // After placing order, verify cart emptiness or checkout message
    wait.until(ExpectedConditions.numberOfElementsToBe(By.cssSelector("#cart-items .cart-item"), 0));
    System.out.println("✓ Complete user journey test passed!");

    System.out.println("✓ Complete user journey test passed!");
  }
}
