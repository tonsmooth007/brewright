package io.github.tonsmooth.di;

import com.microsoft.playwright.Page;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import io.github.tonsmooth.page.BasePage;

import java.util.Collections;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

@DisplayName("PageObjectInjectionExtension")
class PageObjectInjectionExtensionTest {

    // ------------------------------------------------------------------ createModule()

    @Test
    @DisplayName("createModule() returns a non-null PageModule")
    void createModule_returnsNonNullPageModule() {
        Page mockPage = mock(Page.class);
        PageObjectInjectionExtension extension = new PageObjectInjectionExtension();

        PageModule module = extension.createModule(mockPage, Collections.emptySet());

        assertNotNull(module);
    }

    @Test
    @DisplayName("createModule() returns a PageModule that provides the supplied Page")
    void createModule_returnedModule_providesSuppliedPage() {
        Page mockPage = mock(Page.class);
        PageObjectInjectionExtension extension = new PageObjectInjectionExtension();

        PageModule module = extension.createModule(mockPage, Collections.emptySet());

        assertSame(mockPage, module.providePage());
    }

    @Test
    @DisplayName("createModule() with non-empty scanned set returns a valid PageModule")
    void createModule_withScannedPages_returnsValidModule() {
        Page mockPage = mock(Page.class);
        Set<Class<? extends BasePage>> scanned = Set.of(StubPage.class);
        PageObjectInjectionExtension extension = new PageObjectInjectionExtension();

        PageModule module = extension.createModule(mockPage, scanned);

        assertNotNull(module);
        assertSame(mockPage, module.providePage());
    }

    @Test
    @DisplayName("createModule() with null Page propagates IllegalArgumentException from PageModule")
    void createModule_nullPage_throwsIllegalArgumentException() {
        PageObjectInjectionExtension extension = new PageObjectInjectionExtension();
        assertThrows(IllegalArgumentException.class,
                () -> extension.createModule(null, Collections.emptySet()));
    }

    // ------------------------------------------------------------------ timeout configuration

    @Test
    @DisplayName("applyConfiguredTimeouts() applies default and navigation timeouts to Page")
    void applyConfiguredTimeouts_appliesTimeoutsToPage() {
        Page mockPage = mock(Page.class);
        PageObjectInjectionExtension extension = new PageObjectInjectionExtension();

        extension.applyConfiguredTimeouts(mockPage);

        verify(mockPage).setDefaultTimeout(60000.0);
        verify(mockPage).setDefaultNavigationTimeout(60000.0);
    }

    // ------------------------------------------------------------------ page object validation

    @Test
    @DisplayName("validatePageObjectClass() accepts a valid BasePage with Inject constructor")
    void validatePageObjectClass_validPageObject_returnsClass() {
        Class<? extends BasePage> validated =
                PageObjectInjectionExtension.validatePageObjectClass(StubPage.class, new String[]{"test"});

        assertSame(StubPage.class, validated);
    }

    @Test
    @DisplayName("validatePageObjectClass() rejects classes that do not extend BasePage")
    void validatePageObjectClass_notBasePage_throwsIllegalStateException() {
        IllegalStateException ex = assertThrows(IllegalStateException.class,
                () -> PageObjectInjectionExtension.validatePageObjectClass(NotBasePage.class, new String[]{"test"}));

        assertTrue(ex.getMessage().contains("extend BasePage"));
    }

    @Test
    @DisplayName("validatePageObjectClass() rejects BasePage classes without Inject constructor")
    void validatePageObjectClass_missingInjectConstructor_throwsIllegalStateException() {
        IllegalStateException ex = assertThrows(IllegalStateException.class,
                () -> PageObjectInjectionExtension.validatePageObjectClass(MissingInjectPage.class, new String[]{"test"}));

        assertTrue(ex.getMessage().contains("exactly one @Inject constructor"));
    }

    @Test
    @DisplayName("validatePageObjectClass() rejects Inject constructors without Page parameter")
    void validatePageObjectClass_wrongInjectConstructor_throwsIllegalStateException() {
        IllegalStateException ex = assertThrows(IllegalStateException.class,
                () -> PageObjectInjectionExtension.validatePageObjectClass(WrongConstructorPage.class, new String[]{"test"}));

        assertTrue(ex.getMessage().contains("single Playwright Page"));
    }

    // ------------------------------------------------------------------ extensibility (subclass)

    @Test
    @DisplayName("Subclass can override createModule() to return a custom PageModule")
    void subclass_canOverride_createModule() {
        Page mockPage = mock(Page.class);

        PageObjectInjectionExtension custom = new PageObjectInjectionExtension() {
            @Override
            protected PageModule createModule(Page page, Set<Class<? extends BasePage>> scanned) {
                return new PageModule(page, scanned) {
                    /** sentinel to identify this custom module */
                    public boolean isCustom() { return true; }
                };
            }
        };

        PageModule module = custom.createModule(mockPage, Collections.emptySet());
        assertNotNull(module);
        assertSame(mockPage, module.providePage());
    }

    // ------------------------------------------------------------------ helper

    public static class StubPage extends BasePage {
        @jakarta.inject.Inject
        public StubPage(Page page) { super(page); }
    }

    public static class NotBasePage {
        @jakarta.inject.Inject
        public NotBasePage(Page page) {}
    }

    public static class MissingInjectPage extends BasePage {
        public MissingInjectPage(Page page) { super(page); }
    }

    public static class WrongConstructorPage extends BasePage {
        @jakarta.inject.Inject
        public WrongConstructorPage(String ignored) { super(mock(Page.class)); }
    }
}
