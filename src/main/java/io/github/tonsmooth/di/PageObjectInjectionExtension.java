package io.github.tonsmooth.di;

import com.google.inject.Guice;
import com.google.inject.Injector;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.Tracing;
import com.microsoft.playwright.impl.junit.PageExtension;
import org.jspecify.annotations.NonNull;
import org.junit.jupiter.api.extension.AfterTestExecutionCallback;
import org.junit.jupiter.api.extension.BeforeEachCallback;
import org.junit.jupiter.api.extension.ExtensionContext;
import io.github.classgraph.ClassGraph;
import io.github.classgraph.ScanResult;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import io.github.tonsmooth.config.PlaywrightConfig;
import io.github.tonsmooth.page.BasePage;

import java.io.IOException;
import java.lang.reflect.Constructor;
import java.lang.reflect.Modifier;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Arrays;
import java.util.Collections;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * JUnit 5 Extension that creates a Guice {@link Injector} before each test
 * and injects page object fields (annotated with {@code @Inject}) into the test instance.
 * <p>
 * It retrieves the Playwright {@link Page} from Playwright's own JUnit extension and feeds
 * it into the {@link PageModule}, so all page objects receive the correct instance via
 * constructor injection.
 * </p>
 *
 * <h3>Usage — zero configuration (annotation-driven):</h3>
 * <p>Put {@link ScanPackages} on your {@code BaseTest} and annotate each page class with
 * {@link PageObject}. The extension does the rest automatically:</p>
 * <pre>
 * {@code @UsePlaywright(MyOptions.class)}
 * {@code @ExtendWith(PageObjectInjectionExtension.class)}
 * {@code @ScanPackages("com.mycompany.myapp.pages")}
 * public abstract class BaseTest { }
 *
 * {@code @PageObject}
 * public class LoginPage extends BasePage {
 *     {@code @Inject} public LoginPage(Page page) { super(page); }
 * }
 *
 * class LoginTest extends BaseTest {
 *     {@code @Inject} LoginPage loginPage;   // ← populated automatically
 * }
 * </pre>
 *
 * <h3>Advanced usage — custom PageModule:</h3>
 * <p>Subclass this extension and override {@link #createModule(Page, Set)} to supply your
 * own {@link PageModule} subclass:</p>
 * <pre>
 * public class MyExtension extends PageObjectInjectionExtension {
 *     {@code @Override}
 *     protected PageModule createModule(Page page, Set&lt;Class&lt;? extends BasePage&gt;&gt; scanned) {
 *         return new MyPageModule(page, scanned);
 *     }
 * }
 * </pre>
 */
public class PageObjectInjectionExtension implements BeforeEachCallback, AfterTestExecutionCallback {

    private static final Logger log = LoggerFactory.getLogger(PageObjectInjectionExtension.class);
    private static final ExtensionContext.Namespace NAMESPACE =
            ExtensionContext.Namespace.create(PageObjectInjectionExtension.class);
    private static final String PAGE_KEY = "page";
    private static final String TRACE_STARTED_KEY = "traceStarted";
    private static final DateTimeFormatter ARTIFACT_TIMESTAMP =
            DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss-SSS");
    private static final PlaywrightConfig config = PlaywrightConfig.getInstance();

    @Override
    public void beforeEach(@NonNull ExtensionContext context) {
        String testName = context.getDisplayName();
        log.info("──────────────────────────────────────────");
        log.info("Setting up Guice injector for test: [{}]", testName);

        // Retrieve Playwright Page from Playwright's JUnit integration.
        // Uses thread-locals internally, so safe for parallel execution.
        Page page = PageExtension.getOrCreatePage(context);
        log.debug("Playwright Page obtained: {}", page);
        getStore(context).put(PAGE_KEY, page);

        applyConfiguredTimeouts(page);
        startTracingIfEnabled(page, context);

        Set<Class<? extends BasePage>> scannedPages = scanForPageObjects(context);
        log.debug("Page objects discovered: {}", scannedPages.stream()
                .map(Class::getSimpleName).toList());

        Injector injector = Guice.createInjector(createModule(page, scannedPages));
        log.debug("Guice Injector created successfully");

        // Inject all @Inject-annotated fields in the test instance
        Object testInstance = context.getRequiredTestInstance();
        injector.injectMembers(testInstance);
        log.info("Injection complete for test class: [{}]", testInstance.getClass().getSimpleName());
    }

    @Override
    public void afterTestExecution(@NonNull ExtensionContext context) {
        ExtensionContext.Store store = getStore(context);
        Page page = store.remove(PAGE_KEY, Page.class);
        boolean traceStarted = Boolean.TRUE.equals(store.remove(TRACE_STARTED_KEY, Boolean.class));
        boolean failed = context.getExecutionException().isPresent();

        if (page == null) {
            log.debug("No Playwright Page found in extension store for artifact handling");
            return;
        }

        if (failed && config.screenshotOnFailureEnabled()) {
            captureScreenshot(page, context);
        }

        if (traceStarted) {
            stopTracing(page, context, failed);
        }
    }

    /**
     * Applies framework-level Playwright timeouts to the concrete page assigned
     * to the current test.
     *
     * @param page the Playwright page for the current test
     */
    protected void applyConfiguredTimeouts(Page page) {
        double defaultTimeout = Math.max(0, config.defaultTimeout());
        double navigationTimeout = Math.max(0, config.defaultNavigationTimeout());
        page.setDefaultTimeout(defaultTimeout);
        page.setDefaultNavigationTimeout(navigationTimeout);
        log.debug("Applied Playwright timeouts: default={}ms, navigation={}ms",
                (long) defaultTimeout, (long) navigationTimeout);
    }

    private void startTracingIfEnabled(Page page, ExtensionContext context) {
        if (!config.traceOnFailureEnabled()) {
            return;
        }

        try {
            page.context().tracing().start(new Tracing.StartOptions()
                    .setScreenshots(true)
                    .setSnapshots(true)
                    .setSources(true)
                    .setTitle(context.getDisplayName()));
            getStore(context).put(TRACE_STARTED_KEY, true);
            log.debug("Playwright tracing started for test: {}", context.getDisplayName());
        } catch (RuntimeException e) {
            log.warn("Unable to start Playwright tracing for test [{}]", context.getDisplayName(), e);
        }
    }

    private void captureScreenshot(Page page, ExtensionContext context) {
        Path screenshotPath = artifactPath(context, "screenshots", ".png");
        try {
            Files.createDirectories(screenshotPath.getParent());
            page.screenshot(new Page.ScreenshotOptions()
                    .setPath(screenshotPath)
                    .setFullPage(true));
            log.info("Saved failure screenshot: {}", screenshotPath.toAbsolutePath());
        } catch (RuntimeException | IOException e) {
            log.warn("Unable to save failure screenshot for test [{}]", context.getDisplayName(), e);
        }
    }

    private void stopTracing(Page page, ExtensionContext context, boolean failed) {
        try {
            if (failed && config.traceOnFailureEnabled()) {
                Path tracePath = artifactPath(context, "traces", ".zip");
                Files.createDirectories(tracePath.getParent());
                page.context().tracing().stop(new Tracing.StopOptions().setPath(tracePath));
                log.info("Saved failure trace: {}", tracePath.toAbsolutePath());
            } else {
                page.context().tracing().stop();
                log.debug("Discarded Playwright trace for passed test: {}", context.getDisplayName());
            }
        } catch (RuntimeException | IOException e) {
            log.warn("Unable to stop Playwright tracing for test [{}]", context.getDisplayName(), e);
        }
    }

    private static Path artifactPath(ExtensionContext context, String artifactType, String extension) {
        return Paths.get(config.artifactsDir())
                .resolve(artifactType)
                .resolve(artifactBaseName(context) + extension);
    }

    private static String artifactBaseName(ExtensionContext context) {
        String className = context.getRequiredTestClass().getSimpleName();
        String methodName = context.getTestMethod()
                .map(method -> method.getName())
                .orElse(context.getDisplayName());
        String timestamp = LocalDateTime.now().format(ARTIFACT_TIMESTAMP);
        return sanitizeArtifactName(className + "-" + methodName + "-" + timestamp);
    }

    private static String sanitizeArtifactName(String value) {
        return value.replaceAll("[^A-Za-z0-9._-]", "_");
    }

    private static ExtensionContext.Store getStore(ExtensionContext context) {
        return context.getStore(NAMESPACE);
    }

    /**
     * Walks the test-class hierarchy looking for {@link ScanPackages}, then uses
     * ClassGraph to find every class in those packages that is annotated with
     * {@link PageObject} and extends {@link BasePage}.
     *
     * @param context the current JUnit extension context
     * @return an immutable set of discovered page classes; empty when {@link ScanPackages}
     *         is not present
     */
    private Set<Class<? extends BasePage>> scanForPageObjects(ExtensionContext context) {
        ScanPackages scanPackages = findAnnotation(context.getRequiredTestClass(), ScanPackages.class);
        if (scanPackages == null || scanPackages.value().length == 0) {
            log.debug("No @ScanPackages annotation found — skipping classpath scan");
            return Collections.emptySet();
        }

        log.debug("Scanning packages for @PageObject classes: {}", (Object) scanPackages.value());

        try (ScanResult scanResult = new ClassGraph()
                .acceptPackages(scanPackages.value())
                .enableAnnotationInfo()
                .enableClassInfo()
                .scan()) {

            Set<Class<? extends BasePage>> found = scanResult
                    .getClassesWithAnnotation(PageObject.class.getName())
                    .loadClasses()
                    .stream()
                    .map(c -> validatePageObjectClass(c, scanPackages.value()))
                    .collect(Collectors.toUnmodifiableSet());

            log.info("Classpath scan found {} @PageObject class(es) in packages {}",
                    found.size(), scanPackages.value());
            return found;
        }
    }

    @SuppressWarnings("unchecked")
    static Class<? extends BasePage> validatePageObjectClass(
            Class<?> candidate, String[] scannedPackages) {
        if (!BasePage.class.isAssignableFrom(candidate)) {
            throw new IllegalStateException("@PageObject class must extend BasePage: "
                    + candidate.getName() + " (scanned packages: " + Arrays.toString(scannedPackages) + ")");
        }
        if (Modifier.isAbstract(candidate.getModifiers())) {
            throw new IllegalStateException("@PageObject class must be concrete: " + candidate.getName());
        }

        Constructor<?>[] injectConstructors = Arrays.stream(candidate.getDeclaredConstructors())
                .filter(PageObjectInjectionExtension::isInjectConstructor)
                .toArray(Constructor<?>[]::new);

        if (injectConstructors.length != 1) {
            throw new IllegalStateException("@PageObject class must declare exactly one @Inject constructor: "
                    + candidate.getName());
        }

        Class<?>[] parameterTypes = injectConstructors[0].getParameterTypes();
        if (parameterTypes.length != 1 || !Page.class.equals(parameterTypes[0])) {
            throw new IllegalStateException("@PageObject @Inject constructor must accept a single Playwright Page: "
                    + candidate.getName());
        }

        return (Class<? extends BasePage>) candidate;
    }

    private static boolean isInjectConstructor(Constructor<?> constructor) {
        return constructor.isAnnotationPresent(com.google.inject.Inject.class)
                || constructor.isAnnotationPresent(jakarta.inject.Inject.class);
    }

    /**
     * Walks up the class hierarchy to find an annotation, mimicking Spring's
     * {@code AnnotationUtils.findAnnotation} without introducing a Spring dependency.
     *
     * @param clazz          the class to start searching from
     * @param annotationType the annotation type to find
     * @param <A>            annotation type parameter
     * @return the annotation instance, or {@code null} if not found
     */
    private static <A extends java.lang.annotation.Annotation> A findAnnotation(
            Class<?> clazz, Class<A> annotationType) {
        while (clazz != null && clazz != Object.class) {
            A ann = clazz.getAnnotation(annotationType);
            if (ann != null) return ann;
            clazz = clazz.getSuperclass();
        }
        return null;
    }

    /**
     * Factory method that produces the Guice module used to build the injector.
     * <p>
     * Override this in a subclass to substitute your own {@link PageModule}:
     * </p>
     * <pre>
     * {@code @Override}
     * protected PageModule createModule(Page page, Set&lt;Class&lt;? extends BasePage&gt;&gt; scanned) {
     *     return new MyPageModule(page, scanned);
     * }
     * </pre>
     *
     * @param page         the Playwright {@link Page} for the current test
     * @param scannedPages page classes discovered via {@link ScanPackages}; may be empty
     * @return a configured {@link PageModule}; never {@code null}
     */
    protected PageModule createModule(Page page, Set<Class<? extends BasePage>> scannedPages) {
        return new PageModule(page, scannedPages);
    }
}
