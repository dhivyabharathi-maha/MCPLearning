package test;

import org.testng.Assert;
import org.testng.annotations.DataProvider;
import org.testng.annotations.Test;

import driverSetup.DriverSetUp;
import pageObjectModal.FormElements;
import utilities.DataExtraction;

public class FormTest extends DriverSetUp {
	
	@DataProvider(name = "formData")
    public static Object[][] getLoginData() {

        String path = "src/test/resources/TestData/FormData.xlsx";
        return DataExtraction.getTestData(path, "Sheet1");
    }
	@Test(dataProvider="formData")
	public void submitFormTest(String firstName, String lastName,
            String email, String gender,
            String phoneNumber, String dateOfBirth,
            String currentAddress, String uploadFilepath,
            String state, String city) {

		FormElements form=new FormElements(driver);

form.fillForm(firstName, lastName, email, gender,
   phoneNumber, dateOfBirth,
   currentAddress, uploadFilepath,
   state, city);

Assert.assertEquals(
form.getSuccessMessage(),
"Thanks for submitting the form"
);
}
	
}
