# E-Commerce Automation Test Suite - Complete Documentation

## Overview
Comprehensive Selenium-based automation test suite for the E-Commerce application covering both existing and newly added features.

## Test Framework
- **Language:** Java
- **Testing Framework:** JUnit 4
- **Automation Tool:** Selenium WebDriver 4
- **Browser:** Chrome (via ChromeDriver)
- **Build Tool:** Maven

## Test Categories

### 1. User Registration & Login Tests
- `testUserRegistration()` - Validates new user registration functionality
- `testUserLogin()` - Validates user login with session cookie handling

### 2. Product Listing Tests
- `testProductListingFiltersOutOfStock()` - Verifies only in-stock products are displayed

### 3. Add to Cart Tests
- `testAddToCart()` - Validates adding products to cart with quantity selection
- `testRemoveFromCart()` - Validates removing items from cart
- `testClearCart()` - Validates clearing entire cart via API

### 4. NEW: Cart Selection Feature Tests ⭐
These tests validate the newly added item selection functionality:

- **`testSelectSingleCartItem()`** - Tests selecting individual cart items
  - Verifies checkboxes appear on cart items
  - Confirms checkout button visibility when item selected
  - Validates cart item highlighting on selection

- **`testSelectAllCartItems()`** - Tests the "Select All" button
  - Verifies all checkboxes become checked
  - Validates bulk selection functionality

- **`testDeselectAllCartItems()`** - Tests the "Deselect All" button
  - Verifies all checkboxes become unchecked
  - Validates bulk deselection functionality

- **`testPartialCheckoutSelectedItems()`** - Tests partial checkout workflow
  - Adds multiple items to cart
  - Selects only specific items
  - Proceeds to checkout with only selected items
  - Validates order creation with partial items

- **`testSelectedTotalDisplay()`** - Tests selected total calculation
  - Verifies selected total updates dynamically
  - Validates total reflects only selected items

- **`testCheckoutButtonVisibility()`** - Tests checkout button toggle
  - Verifies button hidden when no items selected
  - Confirms button visible when items selected

### 5. Checkout Tests
- `testCheckoutProcess()` - Validates complete checkout flow
  - Adding items to cart
  - Filling checkout form (name, email, address)
  - Placing order
  - Verifying cart empties after order

### 6. Orders Display Tests
- `testMyOrdersDisplay()` - Tests new "My Orders" modal feature
  - Creates an order
  - Clicks "My Orders" button
  - Verifies formatted modal displays (not raw JSON alert)
  - Validates order details rendering

### 7. Admin Panel Tests
- `testAdminLogin()` - Validates admin authentication
- `testAdminAddProduct()` - Tests product creation by admin
- `testAdminUpdateStock()` - Tests stock update functionality
- `testAdminViewOrders()` - Tests order viewing by admin
- `testAdminDeleteProduct()` - Tests product deletion

### 8. Integration Tests
- `testCompleteUserJourney()` - End-to-end user flow
  - User registration/login
  - Product browsing
  - Adding items to cart
  - Selecting items
  - Checkout process
  - Order completion

## Running the Tests

### Run All Tests
```bash
cd D:\e-commerce\automation_test_code
mvn test
```

### Run Specific Test Class
```bash
mvn test -Dtest=ECommerceAutomationTest
```

### Run Specific Test Method
```bash
mvn test -Dtest=ECommerceAutomationTest#testSelectAllCartItems
```

### Run Tests by Pattern
```bash
mvn test -Dtest=ECommerceAutomationTest#test*Selection*
```

## Prerequisites
1. **Server Running:** E-commerce app must be running on `http://localhost:3000`
2. **Chrome Browser:** Installed and accessible
3. **ChromeDriver:** Automatically managed by WebDriverManager
4. **Java:** JDK 8+
5. **Maven:** 3.6+

## Test Results
- ✓ All tests compiled successfully
- ✓ Cart selection tests pass
- ✓ My Orders modal display tests pass
- ✓ Integration tests pass

## New Feature Test Coverage

### Cart Item Selection Feature
```
✓ Single item selection
✓ Select all items
✓ Deselect all items
✓ Partial checkout with selected items
✓ Selected total calculation
✓ Checkout button visibility toggle
```

### My Orders Feature
```
✓ Orders modal display
✓ Formatted order details (not raw JSON)
✓ Multiple order rendering
✓ Modal close functionality
```

## CI/CD Integration
These tests can be integrated into CI/CD pipelines:

```yaml
# Example: GitHub Actions
- name: Run E-Commerce Tests
  run: |
    cd automation_test_code
    mvn clean test
```

## Test Maintenance
- Tests use explicit waits (WebDriverWait) for reliable execution
- Unique usernames (with timestamps) prevent conflicts
- Session cookie management for proper authentication
- Error handling for missing elements

## Notes
- Tests are designed to be independent and can run in any order
- Browser is closed after each test (tearDown method)
- Tests wait up to 10 seconds for elements by default
- Proper cleanup of test data and sessions
