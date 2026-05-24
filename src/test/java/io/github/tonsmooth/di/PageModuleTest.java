package io.github.tonsmooth.di;

import com.google.inject.Guice;
import com.google.inject.Injector;
import com.microsoft.playwright.Page;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import io.github.tonsmooth.page.BasePage;

import java.util.Collections;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.mock;

@DisplayName("PageModule")
class PageModuleTest {

    private Page mockPage;

    @BeforeEach
    void setUp() {
        mockPage = mock(Page.class);
    }

    // ------------------------------------------------------------------ constructors

    @Test
    @DisplayName("Single-arg constructor accepts a valid Page without throwing")
    void constructor_singleArg_validPage_noException() {
        assertDoesNotThrow(() -> new PageModule(mockPage));
    }

    @Test
    @DisplayName("Single-arg constructor with null Page throws IllegalArgumentException")
    void constructor_singleArg_nullPage_throwsIllegalArgumentException() {
        IllegalArgumentException ex = assertThrows(
                IllegalArgumentException.class,
                () -> new PageModule(null)
        );
        assertTrue(ex.getMessage().contains("non-null"),
                "Exception message should mention 'non-null'");
    }

    @Test
    @DisplayName("Two-arg constructor with null Page throws IllegalArgumentException")
    void constructor_twoArg_nullPage_throwsIllegalArgumentException() {
        assertThrows(IllegalArgumentException.class,
                () -> new PageModule(null, Collections.emptySet()));
    }

    @Test
    @DisplayName("Two-arg constructor accepts null scannedPages without throwing (treated as empty)")
    void constructor_twoArg_nullScannedPages_treatedAsEmpty() {
        assertDoesNotThrow(() -> new PageModule(mockPage, null));
    }

    @Test
    @DisplayName("Two-arg constructor accepts an empty scannedPages set without throwing")
    void constructor_twoArg_emptyScannedPages_noException() {
        assertDoesNotThrow(() -> new PageModule(mockPage, Collections.emptySet()));
    }

    // ------------------------------------------------------------------ providePage()

    @Test
    @DisplayName("providePage() returns the same Page instance supplied at construction")
    void providePage_returnsSuppliedPage() {
        PageModule module = new PageModule(mockPage);
        assertSame(mockPage, module.providePage());
    }

    @Test
    @DisplayName("Guice injector created from PageModule can provide a Page")
    void guiceInjector_canProvide_pageInstance() {
        Injector injector = Guice.createInjector(new PageModule(mockPage));
        Page provided = injector.getInstance(Page.class);
        assertSame(mockPage, provided);
    }

    // ------------------------------------------------------------------ configure() / scanned pages

    @Test
    @DisplayName("configure() binds a scanned BasePage subclass into the injector")
    void configure_scannedPage_isBoundInInjector() {
        Set<Class<? extends BasePage>> scanned = Set.of(ConcreteTestPage.class);
        Injector injector = Guice.createInjector(new PageModule(mockPage, scanned));

        ConcreteTestPage page = injector.getInstance(ConcreteTestPage.class);
        assertNotNull(page);
    }

    @Test
    @DisplayName("configure() with empty scanned set still creates a valid injector")
    void configure_emptyScannedPages_injectorIsValid() {
        Injector injector = Guice.createInjector(new PageModule(mockPage, Collections.emptySet()));
        assertNotNull(injector);
    }

    // ------------------------------------------------------------------ subclass / bindPages()

    @Test
    @DisplayName("Subclass can override bindPages() to add explicit bindings")
    void subclass_overrideBindPages_addsExplicitBinding() {
        PageModule customModule = new PageModule(mockPage) {
            @Override
            protected void bindPages() {
                bind(ConcreteTestPage.class);
            }
        };

        Injector injector = Guice.createInjector(customModule);
        ConcreteTestPage page = injector.getInstance(ConcreteTestPage.class);
        assertNotNull(page);
    }

    // ------------------------------------------------------------------ inner test helper

    /**
     * Minimal concrete BasePage used purely for binding tests.
     * Must have an {@code @Inject} constructor so Guice can construct it.
     */
    public static class ConcreteTestPage extends BasePage {
        @jakarta.inject.Inject
        public ConcreteTestPage(Page page) {
            super(page);
        }
    }
}

