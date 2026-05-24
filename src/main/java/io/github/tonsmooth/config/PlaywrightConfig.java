package io.github.tonsmooth.config;

import org.aeonbits.owner.Config;
import org.aeonbits.owner.Config.LoadPolicy;
import org.aeonbits.owner.Config.LoadType;
import org.aeonbits.owner.ConfigFactory;

/**
 * Typed configuration interface for the Playwright test framework, backed by the
 * <a href="http://owner.aeonbits.org/">OWNER</a> library.
 *
 * <p>Configuration values are resolved with a {@link LoadType#MERGE MERGE} policy,
 * which means <em>system properties take precedence</em> over the values defined in
 * {@code classpath:playwright.properties}. This allows CI pipelines or the command
 * line to override any property without changing the checked-in properties file.</p>
 *
 * <h3>Available properties</h3>
 * <table border="1" summary="Playwright configuration properties">
 *   <tr><th>Key</th><th>Default</th><th>Description</th></tr>
 *   <tr><td>{@code default.timeout}</td><td>60000</td><td>Global action timeout in milliseconds</td></tr>
 *   <tr><td>{@code default.navigation.timeout}</td><td>60000</td><td>Navigation timeout in milliseconds</td></tr>
 *   <tr><td>{@code enable.channel}</td><td>true</td><td>Whether to call Playwright {@code Options#setChannel(String)}</td></tr>
 *   <tr><td>{@code browser.channel}</td><td>chrome</td><td>Playwright browser channel (see {@link BrowserChannel})</td></tr>
 *   <tr><td>{@code browser.headless}</td><td>false</td><td>Whether to run the browser without a visible window</td></tr>
 *   <tr><td>{@code browser.slowMo}</td><td>500</td><td>Delay between Playwright actions, in milliseconds</td></tr>
 *   <tr><td>{@code browser.maximized}</td><td>true</td><td>Whether to pass {@code --start-maximized} to the browser</td></tr>
 *   <tr><td>{@code browser.ignoreHttpsErrors}</td><td>true</td><td>Whether browser contexts ignore HTTPS certificate errors</td></tr>
 *   <tr><td>{@code artifacts.dir}</td><td>target/playwright-artifacts</td><td>Root folder for failure artifacts</td></tr>
 *   <tr><td>{@code artifacts.screenshot.enabled}</td><td>true</td><td>Whether to save screenshots on test failure</td></tr>
 *   <tr><td>{@code artifacts.trace.enabled}</td><td>true</td><td>Whether to save Playwright traces on test failure</td></tr>
 *   <tr><td>{@code report.name}</td><td>Brewright Test Report</td><td>HTML report title</td></tr>
 *   <tr><td>{@code report.file.name}</td><td>index.html</td><td>HTML report file name</td></tr>
 *   <tr><td>{@code application.url}</td><td>http://localhost:3000</td><td>Base URL of the application under test</td></tr>
 * </table>
 *
 * <p><b>Obtain an instance via:</b></p>
 * <pre>{@code
 * PlaywrightConfig config = PlaywrightConfig.getInstance();
 * }</pre>
 *
 * @see BrowserChannel
 * @see io.github.tonsmooth.options.BrewrightOptionsFactory
 */
@LoadPolicy(LoadType.MERGE)
@Config.Sources({"system:properties", "classpath:playwright.properties"})
public interface PlaywrightConfig extends Config {

    /**
     * The global default timeout applied to all Playwright actions (e.g. click, fill).
     * <p>Mapped from the {@code default.timeout} property; defaults to {@code 60000} ms.</p>
     *
     * @return timeout in milliseconds
     */
    @Key("default.timeout")
    @DefaultValue("60000")
    double defaultTimeout();

    /**
     * The timeout applied to all navigation operations (e.g. {@code page.navigate()}).
     * <p>Mapped from the {@code default.navigation.timeout} property; defaults to {@code 60000} ms.</p>
     *
     * @return navigation timeout in milliseconds
     */
    @Key("default.navigation.timeout")
    @DefaultValue("60000")
    double defaultNavigationTimeout();

    /**
     * The Playwright browser channel to launch (e.g. {@code "chrome"}, {@code "msedge"}).
     * <p>
     * Mapped from the {@code browser.channel} property; defaults to {@code "chrome"}.
     * The raw value should be validated through {@link BrowserChannel#resolve(String)}.
     * </p>
     *
     * @return the configured browser channel string
     * @see BrowserChannel#resolve(String)
     */
    @Key("browser.channel")
    @DefaultValue("chrome")
    String browserChannel();

    /**
     * Whether the configured browser channel should be applied to Playwright options.
     * <p>
     * When {@code false}, {@code BrewrightOptionsFactory} skips {@code Options#setChannel(String)}
     * and lets Playwright choose its default browser.
     * </p>
     *
     * @return {@code true} when {@code browser.channel} should be applied
     */
    @Key("enable.channel")
    @DefaultValue("true")
    boolean channelEnabled();

    /**
     * Whether Playwright launches the browser in headless mode.
     *
     * @return {@code true} for headless execution; {@code false} for visible browser windows
     */
    @Key("browser.headless")
    @DefaultValue("false")
    boolean browserHeadless();

    /**
     * Delay between Playwright actions in milliseconds.
     *
     * @return slow-motion delay in milliseconds
     */
    @Key("browser.slowMo")
    @DefaultValue("500")
    double browserSlowMo();

    /**
     * Whether to pass {@code --start-maximized} to the launched browser.
     *
     * @return {@code true} when the browser should start maximized
     */
    @Key("browser.maximized")
    @DefaultValue("true")
    boolean browserMaximized();

    /**
     * Whether browser contexts ignore HTTPS certificate errors.
     *
     * @return {@code true} when HTTPS errors should be ignored
     */
    @Key("browser.ignoreHttpsErrors")
    @DefaultValue("true")
    boolean browserIgnoreHttpsErrors();

    /**
     * The base URL of the application under test.
     * <p>
     * Mapped from the {@code application.url} property. This value is used by
     * {@code BasePage.applicationUrl()} so every page object can navigate relative
     * to this root without hard-coding the host.
     * </p>
     * <p>Override at runtime via system property or CI variable:</p>
     * <pre>{@code
     * mvn test -Dapplication.url=https://staging.my-app.com
     * }</pre>
     *
     * @return the base URL string, e.g. {@code "https://askomdch.com"}
     */
    @Key("application.url")
    @DefaultValue("http://localhost:3000")
    String applicationUrl();

    /**
     * Root directory where Playwright failure artifacts are written.
     *
     * @return artifact directory path as a string
     */
    @Key("artifacts.dir")
    @DefaultValue("target/playwright-artifacts")
    String artifactsDir();

    /**
     * Whether a full-page screenshot should be saved when a test fails.
     *
     * @return {@code true} when failure screenshots are enabled
     */
    @Key("artifacts.screenshot.enabled")
    @DefaultValue("true")
    boolean screenshotOnFailureEnabled();

    /**
     * Whether Playwright tracing should be captured and saved when a test fails.
     *
     * @return {@code true} when failure traces are enabled
     */
    @Key("artifacts.trace.enabled")
    @DefaultValue("true")
    boolean traceOnFailureEnabled();

    /**
     * Display name used in the generated HTML report title and heading.
     *
     * @return custom report name
     */
    @Key("report.name")
    @DefaultValue("Brewright Test Report")
    String reportName();

    /**
     * File name used when Brewright auto-generates the HTML report in the
     * default report directory.
     *
     * @return custom report file name
     */
    @Key("report.file.name")
    @DefaultValue("index.html")
    String reportFileName();

    /**
     * Factory method that creates and returns a fully configured {@link PlaywrightConfig}
     * instance, with system properties layered on top of {@code playwright.properties}.
     *
     * @return a thread-safe OWNER-managed proxy implementing {@link PlaywrightConfig}
     */
    static PlaywrightConfig getInstance() {
        return ConfigFactory.create(PlaywrightConfig.class, System.getProperties());
    }
}
