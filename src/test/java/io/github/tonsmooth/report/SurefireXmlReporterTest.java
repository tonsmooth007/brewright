package io.github.tonsmooth.report;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.platform.engine.discovery.DiscoverySelectors;
import org.junit.platform.launcher.LauncherDiscoveryRequest;
import org.junit.platform.launcher.core.LauncherDiscoveryRequestBuilder;
import org.junit.platform.launcher.core.LauncherFactory;
import org.opentest4j.TestAbortedException;
import io.github.tonsmooth.report.SurefireXmlReporter.TestReport;
import io.github.tonsmooth.report.SurefireXmlReporter.TestStatus;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

@DisplayName("SurefireXmlReporter")
class SurefireXmlReporterTest {

    @TempDir
    Path tempDir;

    @Test
    @DisplayName("readReport() aggregates Surefire XML suite counts and test statuses")
    void readReport_aggregatesSurefireXml() throws Exception {
        Path reportsDir = tempDir.resolve("surefire-reports");
        Files.createDirectories(reportsDir);
        Files.writeString(reportsDir.resolve("TEST-com.example.LoginTest.xml"), """
                <?xml version="1.0" encoding="UTF-8"?>
                <testsuite name="com.example.LoginTest" time="1.25" tests="4" errors="1" skipped="1" failures="1">
                  <testcase name="passes" classname="com.example.LoginTest" time="0.10"/>
                  <testcase name="fails" classname="com.example.LoginTest" time="0.20">
                    <failure message="Expected dashboard">stack trace</failure>
                  </testcase>
                  <testcase name="errors" classname="com.example.LoginTest" time="0.30">
                    <error message="Browser crashed">error trace</error>
                  </testcase>
                  <testcase name="skipped" classname="com.example.LoginTest" time="0">
                    <skipped message="disabled"/>
                  </testcase>
                </testsuite>
                """);
        Files.writeString(reportsDir.resolve("com.example.LoginTest.txt"), "ignored");

        TestReport report = new SurefireXmlReporter().readReport(reportsDir);

        assertEquals(1, report.suites().size());
        assertEquals(4, report.tests());
        assertEquals(1, report.passed());
        assertEquals(1, report.failures());
        assertEquals(1, report.errors());
        assertEquals(1, report.skipped());
        assertEquals(1.25, report.timeSeconds());
        assertEquals(2, report.problemCases().size());
        assertTrue(report.problemCases().stream().anyMatch(testCase ->
                testCase.status() == TestStatus.FAILED
                        && testCase.message().contains("Expected dashboard")));
        assertTrue(report.problemCases().stream().anyMatch(testCase ->
                testCase.status() == TestStatus.ERROR
                        && testCase.message().contains("Browser crashed")));
    }

    @Test
    @DisplayName("writeHtmlReport() creates a custom report from Surefire XML")
    void writeHtmlReport_writesEscapedHtmlReport() throws Exception {
        Path reportsDir = tempDir.resolve("surefire-reports");
        Path outputFile = tempDir.resolve("brewright-report").resolve("index.html");
        String previousReportName = System.getProperty("report.name");
        System.setProperty("report.name", "Search Suite Report");
        Files.createDirectories(reportsDir);
        try {
            Files.writeString(reportsDir.resolve("TEST-com.example.SearchTest.xml"), """
                <?xml version="1.0" encoding="UTF-8"?>
                <testsuite name="com.example.SearchTest" time="0.5" tests="1" errors="0" skipped="0" failures="1">
                  <testcase name="rendersResults" classname="com.example.SearchTest" time="0.5">
                    <failure message="Expected &amp;lt;h1&amp;gt;">actual &amp; unexpected</failure>
                  </testcase>
                </testsuite>
                """);

            Path generated = new SurefireXmlReporter().writeHtmlReport(reportsDir, outputFile);
            String html = Files.readString(generated);

            assertEquals(outputFile, generated);
            assertTrue(Files.exists(outputFile));
            assertTrue(html.contains("<title>Search Suite Report</title>"));
            assertTrue(html.contains("<h1>Search Suite Report</h1>"));
            assertTrue(html.contains("com.example.SearchTest"));
            assertTrue(html.contains("class=\"visualization\""));
            assertTrue(html.contains("class=\"pie-chart\""));
            assertTrue(html.contains("conic-gradient"));
            assertTrue(html.contains("class=\"legend-item\""));
            assertTrue(html.contains("<details class=\"suite\">"));
            assertTrue(html.contains("<div class=\"suite-body\">"));
            assertTrue(html.contains("class=\"wrap-cell\""));
            assertTrue(html.contains("class=\"message-cell\""));
            assertTrue(html.contains("rendersResults"));
            assertTrue(html.contains("FAILED"));
            assertTrue(html.contains("Expected &amp;lt;h1&amp;gt;"));
            assertTrue(html.contains("actual &amp; unexpected"));
        } finally {
            restoreProperty("report.name", previousReportName);
        }
    }

    @Test
    @DisplayName("readReport() returns an empty report when the Surefire directory is missing")
    void readReport_missingDirectory_returnsEmptyReport() throws Exception {
        TestReport report = new SurefireXmlReporter().readReport(tempDir.resolve("missing"));

        assertEquals(0, report.tests());
        assertEquals(0, report.suites().size());
        assertEquals(0, report.problemCases().size());
    }

    @Test
    @DisplayName("BrewrightReportListener generates HTML directly from JUnit execution")
    void brewrightReportListener_generatesHtmlReport() throws Exception {
        Path outputFile = tempDir.resolve("brewright-report").resolve("index.html");
        String previousOutput = System.getProperty("brewright.report.output");
        String previousEnabled = System.getProperty("brewright.report.enabled");
        String previousReportName = System.getProperty("report.name");
        String previousReportFileName = System.getProperty("report.file.name");
        System.setProperty("brewright.report.output", outputFile.toString());
        System.setProperty("brewright.report.enabled", "true");
        System.setProperty("report.name", "Listener Suite Report");
        System.setProperty("report.file.name", "ignored-by-explicit-output.html");
        try {
            LauncherDiscoveryRequest request = LauncherDiscoveryRequestBuilder.request()
                    .selectors(DiscoverySelectors.selectClass(SampleReportTests.class))
                    .build();

            LauncherFactory.create().execute(request);

            String html = Files.readString(outputFile);
            assertTrue(Files.exists(outputFile));
            assertTrue(html.contains("Listener Suite Report"));
            assertTrue(html.contains("SampleReportTests"));
            assertTrue(html.contains("<details class=\"suite\">"));
            assertTrue(html.contains("Display name pass"));
            assertTrue(html.contains("Display name fail"));
            assertTrue(html.contains("Display name skip"));
            assertTrue(html.contains("FAILED"));
            assertTrue(html.contains("Skipped"));
            assertTrue(html.contains("listener failure"));
        } finally {
            restoreProperty("brewright.report.output", previousOutput);
            restoreProperty("brewright.report.enabled", previousEnabled);
            restoreProperty("report.name", previousReportName);
            restoreProperty("report.file.name", previousReportFileName);
        }
    }

    @Test
    @DisplayName("defaultOutputFile() uses report.file.name")
    void defaultOutputFile_usesConfiguredReportFileName() {
        String previousReportFileName = System.getProperty("report.file.name");
        System.setProperty("report.file.name", "checkout-smoke.html");
        try {
            assertEquals(Path.of("target", "brewright-report", "checkout-smoke.html"),
                    SurefireXmlReporter.defaultOutputFile());
        } finally {
            restoreProperty("report.file.name", previousReportFileName);
        }
    }

    private static void restoreProperty(String key, String value) {
        if (value == null) {
            System.clearProperty(key);
        } else {
            System.setProperty(key, value);
        }
    }

    static class SampleReportTests {
        @Test
        @DisplayName("Display name pass")
        void passes() {
        }

        @Test
        @DisplayName("Display name fail")
        void fails() {
            throw new AssertionError("listener failure");
        }

        @Test
        @DisplayName("Display name skip")
        void skips() {
            throw new TestAbortedException("not needed");
        }
    }
}
