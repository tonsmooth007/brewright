package io.github.tonsmooth.config;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

@DisplayName("BrowserChannel")
class BrowserChannelTest {

    // ------------------------------------------------------------------ enum constants

    @Test
    @DisplayName("CHROME getValue() returns 'chrome'")
    void chrome_getValue_returnsChrome() {
        assertEquals("chrome", BrowserChannel.CHROME.getValue());
    }

    @Test
    @DisplayName("MSEDGE getValue() returns 'msedge'")
    void msedge_getValue_returnsMsedge() {
        assertEquals("msedge", BrowserChannel.MSEDGE.getValue());
    }

    @Test
    @DisplayName("FIREFOX getValue() returns 'firefox'")
    void firefox_getValue_returnsFirefox() {
        assertEquals("firefox", BrowserChannel.FIREFOX.getValue());
    }

    @Test
    @DisplayName("WEBKIT getValue() returns 'webkit'")
    void webkit_getValue_returnsWebkit() {
        assertEquals("webkit", BrowserChannel.WEBKIT.getValue());
    }

    @Test
    @DisplayName("There are exactly 4 browser channel constants")
    void enumHasFourConstants() {
        assertEquals(4, BrowserChannel.values().length);
    }

    // ------------------------------------------------------------------ resolve() — happy path

    @ParameterizedTest(name = "resolve(''{0}'') returns ''{0}''")
    @ValueSource(strings = {"chrome", "msedge", "firefox", "webkit"})
    @DisplayName("resolve() accepts all lowercase valid channel names")
    void resolve_validLowercase_returnsSameValue(String channel) {
        assertEquals(channel, BrowserChannel.resolve(channel));
    }

    @ParameterizedTest(name = "resolve(''{0}'') is case-insensitive")
    @ValueSource(strings = {"CHROME", "Chrome", "cHrOmE", "MSEDGE", "MsEdge", "FIREFOX", "Firefox", "WEBKIT"})
    @DisplayName("resolve() is case-insensitive")
    void resolve_mixedCase_returnsLowercaseValue(String channel) {
        String result = BrowserChannel.resolve(channel);
        assertEquals(channel.toLowerCase(), result);
    }

    @ParameterizedTest(name = "resolve(''{0}'') strips surrounding whitespace")
    @ValueSource(strings = {" chrome", "chrome ", "  chrome  ", "\tchrome\t"})
    @DisplayName("resolve() trims surrounding whitespace")
    void resolve_whitespace_returnsTrimmednValue(String channel) {
        assertEquals("chrome", BrowserChannel.resolve(channel));
    }

    // ------------------------------------------------------------------ resolve() — fallback

    @Test
    @DisplayName("resolve(null) falls back to 'chrome'")
    void resolve_null_fallsBackToChrome() {
        assertEquals("chrome", BrowserChannel.resolve(null));
    }

    @ParameterizedTest(name = "resolve(''{0}'') falls back to 'chrome' for unknown value")
    @ValueSource(strings = {"safari", "ie", "opera", "", "unknown-browser", "chromium"})
    @DisplayName("resolve() falls back to 'chrome' for unknown channel names")
    void resolve_unknownValues_fallsBackToChrome(String channel) {
        assertEquals("chrome", BrowserChannel.resolve(channel));
    }

    // ------------------------------------------------------------------ resolve() — return contract

    @ParameterizedTest
    @NullSource
    @ValueSource(strings = {"null-ish", "bad"})
    @DisplayName("resolve() never returns null")
    void resolve_neverReturnsNull(String input) {
        assertNotNull(BrowserChannel.resolve(input));
    }
}

