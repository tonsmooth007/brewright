# Brewright

Brewright is a small Java test framework for building Playwright browser tests with JUnit 5, Guice dependency injection, and the Page Object pattern.

It provides reusable infrastructure for:

- configuring Playwright browser launch options
- creating Playwright JUnit options with `BrewrightOptionsFactory`
- reading test settings from `playwright.properties` or JVM system properties
- creating page objects that share the current Playwright `Page`
- injecting page objects into JUnit tests with Guice
- auto-discovering page objects by annotation and package scanning

## Requirements

- Java 25
- Maven
- A Playwright-supported browser channel installed locally, such as Chrome

## Maven Coordinates

```xml
<groupId>io.github.tonsmooth007</groupId>
<artifactId>brewright</artifactId>
<version>1.0-SNAPSHOT</version>
```

Core runtime dependencies currently used by the framework include Playwright
`1.60.0`, JUnit Jupiter `6.1.0`, Guice `7.0.0`, OWNER `1.0.12`,
ClassGraph `4.8.179`, SLF4J `2.0.17`, and Logback `1.5.18`.

## Project Structure

```text
src/main/java/io/github/tonsmooth
├── config
│   ├── BrowserChannel.java
│   └── PlaywrightConfig.java
├── di
│   ├── PageModule.java
│   ├── PageObject.java
│   ├── PageObjectInjectionExtension.java
│   └── ScanPackages.java
├── options
│   └── BrewrightOptionsFactory.java
├── report
│   ├── BrewrightReportListener.java
│   └── SurefireXmlReporter.java
└── page
    └── BasePage.java
```

## Configuration

Default Playwright settings live in:

```text
src/main/resources/playwright.properties
```

Current defaults:

```properties
default.timeout=60000
default.navigation.timeout=60000
enable.channel=true
browser.channel=chrome
browser.headless=false
browser.slowMo=500
browser.maximized=true
browser.ignoreHttpsErrors=true
application.url=http://localhost:3000
artifacts.dir=target/playwright-artifacts
artifacts.screenshot.enabled=true
artifacts.trace.enabled=true
report.name=TonSmooth Test Report
report.file.name=index.html
```

Any value can be overridden from the command line:

```bash
mvn test -Dapplication.url=https://staging.example.com -Dbrowser.channel=msedge
```

`enable.channel` controls whether `BrewrightOptionsFactory` calls
Playwright's `Options#setChannel(...)`. Leave it enabled to launch the
configured browser channel:

```bash
mvn test -Denable.channel=true -Dbrowser.channel=msedge
```

Disable explicit channel selection when you want Playwright to use its default
browser selection:

```bash
mvn test -Denable.channel=false
```

Supported browser channels are:

- `chrome`
- `msedge`
- `firefox`
- `webkit`

Invalid browser channel values fall back to `chrome`.

Browser launch behavior can also be controlled with:

```bash
mvn test -Dbrowser.headless=true -Dbrowser.slowMo=0 -Dbrowser.maximized=false
```

`browser.headless=true` explicitly enables headless mode. With
`browser.headless=false`, Brewright leaves Playwright's `Options.headless`
unset instead of forcing a false value.

When `browser.maximized=true`, Brewright sets the browser context viewport to
`null`, applies `browser.slowMo`, and passes `--start-maximized` in launch
arguments.

## Failure Artifacts

Brewright automatically captures failure diagnostics when enabled:

- full-page screenshots under `target/playwright-artifacts/screenshots`
- Playwright trace ZIP files under `target/playwright-artifacts/traces`

Disable either artifact type with:

```bash
mvn test -Dartifacts.screenshot.enabled=false -Dartifacts.trace.enabled=false
```

## Sample Usage

### 1. Create a Page Object

Annotate page object classes with `@PageObject` and extend `BasePage`.

```java
package com.example.pages;

import com.google.inject.Inject;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.Locator;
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

### 2. Create a Base Test Class

Use Playwright's JUnit extension options and Brewright's page object injection extension.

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

### 3. Inject and Use Page Objects in Tests

```java
package com.example.tests;

import com.google.inject.Inject;
import com.microsoft.playwright.assertions.PlaywrightAssertions;
import org.junit.jupiter.api.Test;
import com.example.pages.LoginPage;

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

If a test needs direct access to Playwright's `Page`, inject it into the test method using Playwright JUnit support:

```java
import com.microsoft.playwright.Page;
import org.junit.jupiter.api.Test;

class SmokeTest extends BaseTest {

    @Test
    void homePageLoads(Page page) {
        page.navigate("http://localhost:3000");
    }
}
```

## Running Tests

Run the unit test suite:

```bash
mvn test
```

The Maven Surefire configuration starts Mockito as a Java agent so tests work correctly on newer JDKs where Mockito cannot self-attach.

## Custom HTML Report

Brewright auto-generates a custom HTML report through a JUnit Platform listener.
When a consuming project has Brewright on the test classpath, this runs during
normal JUnit execution:

```bash
mvn test
```

The default output is:

```text
target/brewright-report/index.html
```

The report includes aggregate metrics, a results pie chart, suite accordions,
and test-case details.

You can disable automatic report generation with:

```bash
mvn test -Dbrewright.report.enabled=false
```

### Report Name And File Name

The report browser-tab title and page heading come from `report.name`:

```properties
report.name=Checkout Smoke Report
```

The generated HTML file name comes from `report.file.name`:

```properties
report.file.name=checkout-smoke.html
```

With the default report directory, that writes:

```text
target/brewright-report/checkout-smoke.html
```

Both values can be overridden from the command line:

```bash
mvn test -Dreport.name="Checkout Smoke Report" -Dreport.file.name=checkout-smoke.html
```

### Full Path Override

Use `brewright.report.output` when you want to override the full output path,
including the directory and file name. This takes precedence over
`report.file.name`.

```bash
mvn test -Dbrewright.report.output=target/custom-report/results.html
```

That writes:

```text
target/custom-report/results.html
```

`SurefireXmlReporter` can also read the JUnit XML files generated by Maven
Surefire and write the same custom HTML format manually.

You can run the reporter manually with custom input and output paths:

```bash
java -cp target/classes io.github.amanigos.report.SurefireXmlReporter \
  target/surefire-reports \
  target/brewright-report/checkout-smoke.html
```

## Examples

See `examples/basic` for a copyable consumer-project example with a base test, page object, and injected test class.

## Explicit Page Binding Alternative

Instead of annotation scanning, you can subclass `PageModule` and bind page objects manually.

```java
package com.example.di;

import com.microsoft.playwright.Page;
import io.github.amanigos.di.PageModule;
import com.example.pages.LoginPage;

public class MyPageModule extends PageModule {

    public MyPageModule(Page page) {
        super(page);
    }

    @Override
    protected void bindPages() {
        bind(LoginPage.class);
    }
}
```

Then subclass `PageObjectInjectionExtension` and override `createModule(...)` to return your custom module.

```java
package com.example.di;

import com.microsoft.playwright.Page;
import io.github.amanigos.di.PageObjectInjectionExtension;
import io.github.amanigos.di.PageModule;
import io.github.amanigos.page.BasePage;

import java.util.Set;

public class MyPageObjectExtension extends PageObjectInjectionExtension {

    @Override
    protected PageModule createModule(Page page, Set<Class<? extends BasePage>> scannedPages) {
        return new MyPageModule(page);
    }
}
```

If you want to combine explicit bindings with auto-scanned page objects, pass
`scannedPages` to a `PageModule` constructor that accepts it.

## Notes

- `BasePage` is intended to be the parent class for all application page objects.
- Each test gets its own Guice injector and Playwright `Page`.
- Configured default and navigation timeouts are applied to the Playwright `Page` before each test.
- `@ScanPackages` is inherited, so it can be placed once on an abstract base test class.
- Page objects should use exactly one `@Inject` constructor with a single `com.microsoft.playwright.Page` parameter. Both `com.google.inject.Inject` and `jakarta.inject.Inject` are recognized.
