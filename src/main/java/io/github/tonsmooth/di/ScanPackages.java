package io.github.tonsmooth.di;

import java.lang.annotation.*;

/**
 * Specifies one or more base packages that {@link PageObjectInjectionExtension} should
 * scan for classes annotated with {@link PageObject}.
 *
 * <p>Place this annotation on your abstract {@code BaseTest} class. Because it is
 * {@code @Inherited}, every concrete test subclass picks it up automatically — no
 * per-test repetition required.</p>
 *
 * <h3>Example:</h3>
 * <pre>{@code
 * @UsePlaywright(MyOptionsFactory.class)
 * @ExtendWith(PageObjectInjectionExtension.class)
 * @ScanPackages("com.mycompany.myapp.pages")   // ← scans this package recursively
 * public abstract class BaseTest { ... }
 * }</pre>
 *
 * <p>Multiple packages are supported:</p>
 * <pre>{@code
 * @ScanPackages({"com.mycompany.feature.pages", "com.mycompany.shared.pages"})
 * }</pre>
 *
 * <p>Every class found in the specified packages that is annotated with {@link PageObject}
 * and extends {@link io.github.tonsmooth.page.BasePage} will be bound automatically
 * in Guice — no changes to {@code PageModule} needed.</p>
 *
 * @see PageObject
 * @see PageObjectInjectionExtension
 */
@Documented
@Inherited                       // subclasses of BaseTest inherit this automatically
@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.TYPE)
public @interface ScanPackages {

    /**
     * One or more base package names to scan recursively for {@link PageObject} classes.
     *
     * @return package names; must not be empty
     */
    String[] value();
}
