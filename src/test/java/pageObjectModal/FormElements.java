package pageObjectModal;

import org.openqa.selenium.JavascriptExecutor;
import org.openqa.selenium.Keys;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.FindBy;
import org.openqa.selenium.support.PageFactory;

import driverSetup.DriverSetUp;
import lombok.Getter;
import lombok.Setter;
@Getter
@Setter
public class FormElements extends DriverSetUp {
	WebDriver driver;
public FormElements(WebDriver driver) {
	this.driver=driver;
	PageFactory.initElements(driver, this);
}
@FindBy(id="firstName")
private WebElement firstName;
@FindBy(id = "lastName")
private WebElement lastNameInput;

@FindBy(id = "userEmail")
private WebElement userEmailInput;

@FindBy(xpath= "//label[@for='gender-radio-1']")
private WebElement genderMaleRadio;
@FindBy(xpath = "//label[@for='gender-radio-2']")
private WebElement genderFemaleRadio;

@FindBy(xpath = "//label[@for='gender-radio-3']")
private WebElement genderOtherRadio;

@FindBy(id = "userNumber")
private WebElement userPhoneInput;

@FindBy(id = "dateOfBirthInput")
private WebElement dateOfBirthInput;

@FindBy(id = "subjectsInput")
private WebElement subjectsInput;

@FindBy(id = "hobbies-checkbox-1")
private WebElement hobbiesSportsCheckbox;

@FindBy(id = "hobbies-checkbox-2")
private WebElement hobbiesReadingCheckbox;

@FindBy(id = "hobbies-checkbox-3")
private WebElement hobbiesMusicCheckbox;

@FindBy(id = "uploadPicture")
private WebElement uploadPictureInput;

@FindBy(id = "currentAddress")
private WebElement currentAddressTextarea;

@FindBy(id = "state")
private WebElement stateDropdown;

@FindBy(id = "city")
private WebElement cityDropdown;

@FindBy(id = "submit")
private WebElement submitButton;

@FindBy(className = "modal-title")
private WebElement successMessage;

@FindBy(className = "modal-body")
private WebElement successModal;
public void fillForm(String fName, String lName, String email,
        String gender, String phone, String dob,
        String address, String filePath,
        String state, String city) {

firstName.sendKeys(fName);
lastNameInput.sendKeys(lName);
userEmailInput.sendKeys(email);
selectGender(gender);
userPhoneInput.sendKeys(phone);
setDOB(dob);
currentAddressTextarea.sendKeys(address);
 String filePath1 =System.getProperty("user.dir") +filePath;
uploadPictureInput.sendKeys(filePath1);
selectStateAndCity(state, city);
submitButton.click();
}

private void selectGender(String gender) {

    WebElement genderElement;

    if (gender.equalsIgnoreCase("male")) {
        genderElement = genderMaleRadio;
    } else if (gender.equalsIgnoreCase("female")) {
        genderElement = genderFemaleRadio;
    } else {
        genderElement = genderOtherRadio;
    }

    ((JavascriptExecutor) driver)
            .executeScript("arguments[0].scrollIntoView(true);", genderElement);

    genderElement.click();
}

private void setDOB(String dob) {
dateOfBirthInput.click();
dateOfBirthInput.sendKeys(Keys.CONTROL + "a");
dateOfBirthInput.sendKeys(dob);
dateOfBirthInput.sendKeys(Keys.ENTER);
}

private void selectStateAndCity(String state, String city) {
stateDropdown.sendKeys(state);
stateDropdown.sendKeys(Keys.ENTER);

cityDropdown.sendKeys(city);
cityDropdown.sendKeys(Keys.ENTER);
}

public String getSuccessMessage() {
return successMessage.getText();
}
}
