package io.github.tonsmooth.di;

import java.lang.annotation.*;

/**
 * Marks a class as a Page Object that should be automatically discovered and bound
 * by Guice when classpath scanning is enabled via {@link ScanPackages}.
 *
 * <h3>Rules for annotated classes:</h3>
 * <ol>
 *   <li>Must extend {@link io.github.tonsmooth.page.BasePage}.</li>
 *   <li>Must have a single constructor annotated with {@code @Inject} that accepts a
 *       Playwright {@link com.microsoft.playwright.Page}.</li>
 * </ol>
 *
 * <h3>Example:</h3>
 * <pre>{@code
 * @PageObject
 * public class LoginPage extends BasePage {
 *
 *     @Inject
 *     public LoginPage(Page page) {
 *         super(page);
 *     }
 *
 *     public void login(String user, String password) { ... }
 * }
 * }</pre>
 *
 * <p>No explicit binding in {@code PageModule} is needed — the framework discovers,
 * validates, and binds the class automatically before each test.</p>
 *
 * @see ScanPackages
 */
@Documented
@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.TYPE)
public @interface PageObject {
}

