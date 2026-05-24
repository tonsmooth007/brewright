# Basic Brewright Consumer Example

This example shows the shape of a project that consumes Brewright.

## Base Test

```java
package com.example.tests;

import com.microsoft.playwright.junit.UsePlaywright;
import org.junit.jupiter.api.extension.ExtendWith;
import io.github.amanigos.di.PageObjectInjectionExtension;
import io.github.amanigos.di.ScanPackages;
import io.github.amanigos.options.BrewrightOptionsFactory;

@UsePlaywright(BrewrightOptionsFactory.class)
@ExtendWith(PageObjectInjectionExtension.class)
@ScanPackages("com.example.pages")
public abstract class BaseTest {
}
```

## Page Object

```java
package com.example.pages;

import com.google.inject.Inject;
import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import io.github.amanigos.di.PageObject;
import io.github.amanigos.page.BasePage;

@PageObject
public class LoginPage extends BasePage {

    @Inject
    public LoginPage(Page page) {
        super(page);
    }

    @Override
    public void open() {
        navigateTo(applicationUrl() + "/login");
    }

    public void login(String username, String password) {
        page.fill("#username", username);
        page.fill("#password", password);
        page.click("button[type='submit']");
    }

    public Locator dashboardHeading() {
        return page.locator("h1");
    }
}
```

## Test

```java
package com.example.tests;

import com.google.inject.Inject;
import com.microsoft.playwright.assertions.PlaywrightAssertions;
import com.example.pages.LoginPage;
import org.junit.jupiter.api.Test;

class LoginTest extends BaseTest {

    @Inject
    private LoginPage loginPage;

    @Test
    void userCanLogin() {
        loginPage.open();
        loginPage.login("demo", "password");

        PlaywrightAssertions.assertThat(loginPage.dashboardHeading()).containsText("Dashboard");
    }
}
```

## Runtime Overrides

```bash
mvn test \
  -Dapplication.url=https://staging.example.com \
  -Dbrowser.channel=chrome \
  -Dbrowser.headless=true \
  -Dbrowser.slowMo=0
```

When a test fails, Brewright writes artifacts under `target/playwright-artifacts` by default:

```text
target/playwright-artifacts/screenshots
target/playwright-artifacts/traces
```
