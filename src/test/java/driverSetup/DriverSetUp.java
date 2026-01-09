package driverSetup;

import java.time.Duration;

import org.openqa.selenium.WebDriver;
import org.openqa.selenium.chrome.ChromeDriver;
import org.testng.annotations.AfterClass;
import org.testng.annotations.BeforeClass;

import io.github.bonigarcia.wdm.WebDriverManager;

public class DriverSetUp {
protected WebDriver driver;

@BeforeClass
public void Driverlaunch() {
	WebDriverManager.chromedriver().setup();
	driver=new ChromeDriver();
	driver.manage().timeouts().implicitlyWait(Duration.ofSeconds(10));
	driver.manage().window().maximize();
	driver.get("https://demoqa.com/automation-practice-form");
	System.out.println("Driver launched with desired url");
}
@AfterClass
public void quit() {
	if(driver!=null)
	driver.quit();
	System.out.println("driver closed successfully");
}
}
