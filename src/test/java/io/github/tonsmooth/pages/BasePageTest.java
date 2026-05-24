package io.github.tonsmooth.pages;

import com.microsoft.playwright.Page;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import io.github.tonsmooth.config.PlaywrightConfig;
import io.github.tonsmooth.page.BasePage;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@DisplayName("BasePage")
class BasePageTest {

    private Page mockPage;
    private ConcreteTestPage basePage;

    @BeforeEach
    void setUp() {
        mockPage = mock(Page.class);
        basePage = new ConcreteTestPage(mockPage);
    }

    // ------------------------------------------------------------------ constructor

    @Test
    @DisplayName("Constructor stores the supplied Page instance")
    void constructor_storesPage() {
        assertSame(mockPage, basePage.exposedPage(),
                "The 'page' field should hold the exact Page instance passed at construction");
    }

    // ------------------------------------------------------------------ getTitle()

    @Test
    @DisplayName("getTitle() delegates to page.title()")
    void getTitle_delegatesToPageTitle() {
        when(mockPage.title()).thenReturn("My Page Title");

        String title = basePage.getTitle();

        assertEquals("My Page Title", title);
        verify(mockPage).title();
    }

    @Test
    @DisplayName("getTitle() returns empty string when page has no title")
    void getTitle_returnsEmptyStringIfNoTitle() {
        when(mockPage.title()).thenReturn("");

        assertEquals("", basePage.getTitle());
    }

    // ------------------------------------------------------------------ getUrl()

    @Test
    @DisplayName("getUrl() delegates to page.url()")
    void getUrl_delegatesToPageUrl() {
        when(mockPage.url()).thenReturn("https://example.com/about");

        String url = basePage.getUrl();

        assertEquals("https://example.com/about", url);
        verify(mockPage).url();
    }

    // ------------------------------------------------------------------ navigateTo()

    @Test
    @DisplayName("navigateTo() delegates to page.navigate() with the given URL")
    void navigateTo_delegatesToPageNavigate() {
        String targetUrl = "https://example.com/login";

        basePage.navigateTo(targetUrl);

        verify(mockPage).navigate(targetUrl);
    }

    @Test
    @DisplayName("navigateTo() passes the exact URL string to page.navigate()")
    void navigateTo_passesExactUrl() {
        String targetUrl = "https://staging.example.com/dashboard?debug=true";

        basePage.navigateTo(targetUrl);

        verify(mockPage, times(1)).navigate(targetUrl);
        verifyNoMoreInteractions(mockPage);
    }

    // ------------------------------------------------------------------ applicationUrl()

    @Test
    @DisplayName("applicationUrl() returns a non-null, non-blank URL from config")
    void applicationUrl_returnsNonBlankUrl() {
        String url = basePage.exposedApplicationUrl();
        assertNotNull(url);
        assertFalse(url.isBlank(), "applicationUrl should not be blank");
    }

    @Test
    @DisplayName("applicationUrl() returns the same value as PlaywrightConfig.getInstance().applicationUrl()")
    void applicationUrl_matchesPlaywrightConfig() {
        String configUrl = PlaywrightConfig.getInstance().applicationUrl();
        assertEquals(configUrl, basePage.exposedApplicationUrl());
    }

    // ------------------------------------------------------------------ open()

    @Test
    @DisplayName("open() calls page.navigate() with the applicationUrl")
    void open_callsNavigateWithApplicationUrl() {
        String expectedUrl = PlaywrightConfig.getInstance().applicationUrl();

        basePage.open();

        verify(mockPage).navigate(expectedUrl);
    }

    @Test
    @DisplayName("open() calls page.navigate() exactly once")
    void open_callsNavigateExactlyOnce() {
        basePage.open();

        verify(mockPage, times(1)).navigate(anyString());
    }

    // ------------------------------------------------------------------ concrete subclass for testing

    /**
     * Minimal concrete implementation of the abstract {@link BasePage} that
     * exposes protected members for assertion purposes.
     */
    static class ConcreteTestPage extends BasePage {

        ConcreteTestPage(Page page) {
            super(page);
        }

        /** Exposes the protected {@code page} field for assertions. */
        Page exposedPage() {
            return page;
        }

        /** Exposes the protected {@code applicationUrl()} method for assertions. */
        String exposedApplicationUrl() {
            return applicationUrl();
        }
    }
}

