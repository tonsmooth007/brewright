package io.github.tonsmooth.page;

import com.microsoft.playwright.Page;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import io.github.tonsmooth.config.PlaywrightConfig;

/**
 * Abstract base class for all Page Object classes in this framework.
 * <p>
 * {@code BasePage} holds the shared Playwright {@link Page} instance that is injected
 * at construction time (via Guice's constructor injection) and provides a set of
 * convenience methods that are common to every page in the application under test.
 * </p>
 *
 * <p>Concrete page objects must extend this class and call
 * {@code super(page)} in their own {@code @Inject}-annotated constructor:</p>
 * <pre>{@code
 * public class MyPage extends BasePage {
 *     @Inject
 *     public MyPage(Page page) {
 *         super(page);
 *     }
 * }
 * }</pre>
 *
 */
public abstract class BasePage {

    /**
     * Framework-level infrastructure logger — always named after {@code BasePage}
     * so it is always routed through the {@code org.tonsmoothguru} logger hierarchy,
     * regardless of which consuming project calls these methods.
     * <p>
     * This is intentionally {@code private static final} so that calls inside
     * {@link #navigateTo}, {@link #open}, {@link #getTitle}, {@link #getUrl} always
     * stay under the {@code org.tonsmoothguru} namespace and are never re-routed to
     * a consuming project's package logger.
     * </p>
     */
    private static final Logger FRAMEWORK_LOG = LoggerFactory.getLogger(BasePage.class);

    /**
     * Page-level logger named after the <em>concrete subclass</em> so that log lines
     * from a consuming project's {@code LoginPage} show {@code LoginPage} in the output,
     * not {@code BasePage}.
     *
     * <p>Use this in subclasses for domain-specific messages:</p>
     * <pre>{@code
     * public LoginPage fillCredentials(String user, String pwd) {
     *     log.info("Filling credentials for user: {}", user);
     *     page.fill("#username", user);
     *     page.fill("#password", pwd);
     *     return this;
     * }
     * }</pre>
     */
    protected final Logger log = LoggerFactory.getLogger(getClass());

    /**
     * The Playwright {@link Page} instance shared by this page object.
     * Subclasses may access it directly to locate elements and perform interactions.
     */
    protected final Page page;

    /**
     * Constructs a {@code BasePage} with the given Playwright {@link Page}.
     *
     * @param page the Playwright page to be used by this page object; must not be {@code null}
     */
    protected BasePage(Page page) {
        this.page = page;
    }

    /**
     * Returns the title of the currently loaded page.
     *
     * @return the page title as a {@link String}; empty string if the page has no title
     */
    public String getTitle() {
        String title = page.title();
        FRAMEWORK_LOG.debug("[{}] Page title retrieved: '{}'", getClass().getSimpleName(), title);
        return title;
    }

    /**
     * Returns the URL of the currently loaded page.
     *
     * @return the current page URL as a {@link String}
     */
    public String getUrl() {
        String url = page.url();
        FRAMEWORK_LOG.debug("[{}] Current URL: '{}'", getClass().getSimpleName(), url);
        return url;
    }

    /**
     * Navigates the browser to the specified URL and waits for the page to load.
     *
     * @param url the absolute URL to navigate to (e.g. {@code "https://askomdch.com/"})
     */
    public void navigateTo(String url) {
        FRAMEWORK_LOG.info("[{}] Navigating to: {}", getClass().getSimpleName(), url);
        page.navigate(url);
    }

    /**
     * Returns the base URL of the application under test, as configured by the
     * {@code application.url} property in {@code playwright.properties} (or overridden
     * via a system property / CI variable).
     *
     * <p>Use this in concrete page objects to build navigation URLs without
     * hard-coding the host:</p>
     * <pre>{@code
     * public LoginPage open() {
     *     navigateTo(applicationUrl() + "/login");
     *     return this;
     * }
     * }</pre>
     *
     * @return the configured base URL, e.g. {@code "https://askomdch.com"}
     */
    protected String applicationUrl() {
        return PlaywrightConfig.getInstance().applicationUrl();
    }

    /**
     * Navigates to the application base URL (i.e. the home / root of the app).
     * Equivalent to calling {@code navigateTo(applicationUrl())}.
     *
     * <p>Override in a concrete page object when the page has a specific sub-path:</p>
     * <pre>{@code
     * @Override
     * public StorePage open() {
     *     navigateTo(applicationUrl() + "/store");
     *     return this;
     * }
     * }</pre>
     *
     * @return this {@code BasePage} instance (subclasses may return their own type
     *         via covariant override)
     */
    public void open() {
        String url = applicationUrl();
        FRAMEWORK_LOG.info("[{}] Opening application at base URL: {}", getClass().getSimpleName(), url);
        navigateTo(url);
    }
}
