package io.github.tonsmooth.di;

import com.google.inject.AbstractModule;
import com.google.inject.Provides;
import com.microsoft.playwright.Page;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import io.github.tonsmooth.page.BasePage;

import java.util.Collections;
import java.util.Set;

/**
 * Guice module that binds the Playwright {@link Page} instance and all Page Object classes.
 * <p>
 * The Playwright {@link Page} is provided externally (from JUnit's Playwright extension)
 * and passed into this module at construction time. All page objects receive it via
 * constructor injection.
 * </p>
 *
 * <h3>Thread safety / parallel execution:</h3>
 * <p>A new {@code Injector} (and therefore a new {@code PageModule}) is created
 * per test method by {@code PageObjectInjectionExtension}. Each injector captures the thread-local
 * {@link Page} that Playwright assigned to that test, so parallel tests never
 * share page objects or browser state.</p>
 *
 * <h3>Option A — explicit bindings (subclass):</h3>
 * <p>Subclass {@code PageModule} and override {@link #bindPages()} to register your own
 * page objects:</p>
 * <pre>
 * public class MyPageModule extends PageModule {
 *     public MyPageModule(Page page) { super(page); }
 *
 *     {@code @Override}
 *     protected void bindPages() {
 *         bind(LoginPage.class);
 *         bind(DashboardPage.class);
 *     }
 * }
 * </pre>
 *
 * <h3>Option B — annotation-driven auto-binding (recommended for consuming projects):</h3>
 * <p>Annotate page classes with {@link PageObject} and put {@link ScanPackages} on your
 * {@code BaseTest}. The framework discovers and binds them automatically — no subclassing needed:</p>
 * <pre>
 * {@code @PageObject}
 * public class LoginPage extends BasePage {
 *     {@code @Inject}
 *     public LoginPage(Page page) { super(page); }
 * }
 *
 * {@code @ScanPackages("com.mycompany.pages")}
 * {@code @ExtendWith(PageObjectInjectionExtension.class)}
 * public abstract class BaseTest { ... }
 * </pre>
 */
public class PageModule extends AbstractModule {

    private static final Logger log = LoggerFactory.getLogger(PageModule.class);

    private final Page page;
    private final Set<Class<? extends BasePage>> scannedPages;

    /**
     * Creates a {@code PageModule} with no auto-scanned pages.
     * Explicit bindings from {@link #bindPages()} are still applied.
     *
     * @param page the Playwright {@link Page} for this test; must not be {@code null}
     */
    public PageModule(Page page) {
        this(page, Collections.emptySet());
    }

    /**
     * Creates a {@code PageModule} that also binds a set of page classes discovered
     * by classpath scanning (driven by {@link ScanPackages} + {@link PageObject}).
     *
     * @param page         the Playwright {@link Page} for this test; must not be {@code null}
     * @param scannedPages page classes found via {@link ScanPackages}; may be empty
     */
    public PageModule(Page page, Set<Class<? extends BasePage>> scannedPages) {
        if (page == null) {
            throw new IllegalArgumentException(
                    "PageModule requires a non-null Playwright Page. " +
                    "Make sure the Playwright JUnit extension has created the page before constructing this module."
            );
        }
        this.page = page;
        this.scannedPages = scannedPages != null ? scannedPages : Collections.emptySet();
    }

    /**
     * Override this in a subclass to explicitly bind your own page objects.
     * <p>
     * When using {@link ScanPackages} + {@link PageObject} you do not need to override
     * this — scanned pages are bound automatically.
     * </p>
     */
    protected void bindPages() {
        // no-op by default — consuming projects override to add their page bindings
    }

    @Override
    protected final void configure() {
        bindPages();
        // Bind every class discovered via @ScanPackages / @PageObject
        scannedPages.forEach(pageClass -> {
            log.debug("Binding page object: {}", pageClass.getSimpleName());
            bind(pageClass);
        });
        log.debug("PageModule configuration complete. Total bindings: {}", scannedPages.size());
    }

    /**
     * Provides the Playwright {@link Page} instance to all page objects in this injector.
     * <p>No {@code @Singleton} is needed — each injector is scoped to a single test method,
     * so the {@link Page} is naturally unique per injector.</p>
     *
     * @return the Playwright {@link Page} for the current test; never {@code null}
     */
    @Provides
    public Page providePage() {
        return page;
    }
}
