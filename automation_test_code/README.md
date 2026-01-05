# E-Commerce Automation Testing Suite

Comprehensive Selenium automation test suite for the E-Commerce application built with Java.

## Test Coverage

### User Management Tests
- ✅ User Registration
- ✅ User Login
- ✅ Complete User Journey (Integration Test)

### Product & Shopping Tests
- ✅ Product Listing with Stock Filter
- ✅ Add to Cart
- ✅ Remove from Cart
- ✅ Clear Cart
- ✅ Checkout Process

### Admin Panel Tests
- ✅ Admin Login
- ✅ Add New Products
- ✅ Update Product Stock
- ✅ Delete Products
- ✅ View Customer Orders

## Prerequisites

1. **Java Development Kit (JDK)**
   - JDK 11 or higher
   - Download from: https://www.oracle.com/java/technologies/downloads/

2. **Maven**
   - Maven 3.6 or higher
   - Download from: https://maven.apache.org/download.cgi

3. **Google Chrome Browser**
   - Required for WebDriver testing
   - Download from: https://www.google.com/chrome/

4. **E-Commerce App Running**
   - Ensure the e-commerce server is running on `http://localhost:3000`
   - Run from D:\e-commerce: `npm start`

## Setup Instructions

### 1. Navigate to the Test Project
```bash
cd D:\e-commerce\automation_test_code
```

### 2. Install Dependencies
```bash
mvn clean install
```

This command will:
- Download all required dependencies (Selenium, JUnit, WebDriverManager, etc.)
- Compile the test code
- Prepare the test environment

## Running Tests

### Run All Tests
```bash
mvn test
```

### Run Specific Test Class
```bash
mvn test -Dtest=ECommerceAutomationTest
```

### Run Specific Test Method
```bash
mvn test -Dtest=ECommerceAutomationTest#testUserLogin
```

### Run Tests with Verbose Output
```bash
mvn test -X
```

## Available Test Methods

| Test Method | Description |
|---|---|
| `testUserRegistration()` | Tests user registration with unique username |
| `testUserLogin()` | Tests user login functionality |
| `testProductListingFiltersOutOfStock()` | Verifies out-of-stock products are hidden |
| `testAddToCart()` | Tests adding products to cart with quantity |
| `testRemoveFromCart()` | Tests removing items from cart |
| `testClearCart()` | Tests clearing all cart items |
| `testCheckoutProcess()` | Tests complete checkout flow |
| `testAdminLogin()` | Tests admin authentication |
| `testAdminAddProduct()` | Tests adding new products in admin panel |
| `testAdminUpdateStock()` | Tests updating product stock |
| `testAdminViewOrders()` | Tests viewing all customer orders |
| `testAdminDeleteProduct()` | Tests deleting products |
| `testCompleteUserJourney()` | Integration test for full user flow |

## Project Structure

```
automation_test_code/
├── pom.xml
└── src/
    └── test/
        └── java/
            └── com/
                └── ecommerce/
                    └── ECommerceAutomationTest.java
```

## Dependencies

- **Selenium WebDriver 4.15.0** - Browser automation
- **JUnit 4.13.2** - Testing framework
- **WebDriverManager 5.6.3** - Automatic WebDriver management
- **Log4j 2.21.0** - Logging framework

## Test Execution Notes

1. **ChromeDriver Automatic Download**
   - WebDriverManager automatically downloads the correct ChromeDriver version
   - No manual driver configuration needed

2. **Wait Strategies**
   - Tests use explicit waits (10 seconds) for element visibility
   - Waits for elements to be clickable before interaction

3. **Test Data**
   - Uses dynamic usernames with timestamps for unique registration tests
   - Default admin credentials: `admin/admin`

4. **Browser Management**
   - Chrome browser is launched in normal mode
   - Browser is automatically closed after each test
   - Implicit wait: 10 seconds

## Troubleshooting

### Chrome Not Found
```
If you get a ChromeDriver error, ensure Chrome is installed and accessible
Install Chrome from: https://www.google.com/chrome/
```

### Application Not Accessible
```
Ensure the e-commerce server is running:
cd D:\e-commerce
npm start
Server should be running on http://localhost:3000
```

### Maven Not Found
```
Ensure Maven is installed and added to system PATH
Test with: mvn --version
```

### Test Timeout
```
If tests timeout, increase the wait duration in the code:
wait = new WebDriverWait(driver, Duration.ofSeconds(20));
```

## Sample Test Output

```
TEST: User Login
✓ User login successful

TEST: Product Listing with Stock Filter
Number of products displayed: 4
✓ All displayed products have available stock

TEST: Checkout Process
✓ Checkout process completed successfully

TEST: Admin Add Product
✓ Product added by admin: Test Product 1234567890

TEST: Complete User Journey (Integration Test)
Step 1: Logging in...
Step 2: Adding products to cart...
Step 3: Viewing cart...
Step 4: Proceeding to checkout...
✓ Complete user journey test passed!
```

## Test Reports

After running tests, view the test report:
```bash
cat target/surefire-reports/com.ecommerce.ECommerceAutomationTest.txt
```

## Extending Tests

To add new test methods:

1. Add a new method to `ECommerceAutomationTest.java`
2. Annotate with `@Test`
3. Use existing helper methods (`loginUser()`, `loginAsAdmin()`, `addProductToCart()`)
4. Use wait strategies for element synchronization

Example:
```java
@Test
public void testNewFeature() {
  System.out.println("TEST: New Feature");
  driver.get(baseUrl);
  
  // Test code here
  
  System.out.println("✓ New feature test passed!");
}
```

## CI/CD Integration

To integrate with CI/CD pipeline:

```bash
# Example: GitHub Actions, Jenkins, etc.
mvn clean test -DskipITs=false
```

## License

This test suite is part of the E-Commerce application testing framework.

## Support

For issues or questions:
1. Check browser console logs in the test output
2. Verify all prerequisites are installed
3. Ensure the e-commerce app is running
4. Review test logs in `target/surefire-reports/`

---

**Last Updated:** January 5, 2026
**Test Framework Version:** Selenium 4.15.0
**Java Version:** 11+
