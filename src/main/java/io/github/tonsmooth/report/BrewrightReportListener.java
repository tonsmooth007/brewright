package io.github.tonsmooth.report;

import org.junit.platform.engine.TestExecutionResult;
import org.junit.platform.engine.TestSource;
import org.junit.platform.engine.support.descriptor.ClassSource;
import org.junit.platform.engine.support.descriptor.MethodSource;
import org.junit.platform.launcher.TestExecutionListener;
import org.junit.platform.launcher.TestIdentifier;
import org.junit.platform.launcher.TestPlan;
import io.github.tonsmooth.report.SurefireXmlReporter.TestCaseResult;
import io.github.tonsmooth.report.SurefireXmlReporter.TestReport;
import io.github.tonsmooth.report.SurefireXmlReporter.TestStatus;
import io.github.tonsmooth.report.SurefireXmlReporter.TestSuiteResult;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

/**
 * JUnit Platform listener that auto-generates the Brewright HTML report for consumers.
 */
public class BrewrightReportListener implements TestExecutionListener {

    private static final String ENABLED_PROPERTY = "brewright.report.enabled";
    private static final String OUTPUT_PROPERTY = "brewright.report.output";

    private final Map<String, Long> startedAtNanos = new ConcurrentHashMap<>();
    private final List<TestCaseResult> testCases = new ArrayList<>();
    private TestPlan testPlan;

    @Override
    public void testPlanExecutionStarted(TestPlan testPlan) {
        this.testPlan = testPlan;
        startedAtNanos.clear();
        synchronized (testCases) {
            testCases.clear();
        }
    }

    @Override
    public void executionStarted(TestIdentifier testIdentifier) {
        if (testIdentifier.isTest()) {
            startedAtNanos.put(testIdentifier.getUniqueId(), System.nanoTime());
        }
    }

    @Override
    public void executionSkipped(TestIdentifier testIdentifier, String reason) {
        if (testIdentifier.isTest()) {
            addTestCase(testIdentifier, TestStatus.SKIPPED, 0.0, reason == null ? "" : reason);
        }
    }

    @Override
    public void executionFinished(TestIdentifier testIdentifier, TestExecutionResult testExecutionResult) {
        if (!testIdentifier.isTest()) {
            return;
        }

        double timeSeconds = elapsedSeconds(testIdentifier);
        TestExecutionResult.Status status = testExecutionResult.getStatus();
        if (status == TestExecutionResult.Status.SUCCESSFUL) {
            addTestCase(testIdentifier, TestStatus.PASSED, timeSeconds, "");
            return;
        }
        if (status == TestExecutionResult.Status.ABORTED) {
            addTestCase(testIdentifier, TestStatus.SKIPPED, timeSeconds, diagnosticMessage(testExecutionResult));
            return;
        }

        Throwable throwable = testExecutionResult.getThrowable().orElse(null);
        TestStatus testStatus = throwable instanceof AssertionError ? TestStatus.FAILED : TestStatus.ERROR;
        addTestCase(testIdentifier, testStatus, timeSeconds, diagnosticMessage(testExecutionResult));
    }

    @Override
    public void testPlanExecutionFinished(TestPlan testPlan) {
        if (!isEnabled()) {
            return;
        }

        try {
            Path generated = new SurefireXmlReporter().writeHtmlReport(buildReport(), outputFile());
            System.out.println("Brewright report generated: " + generated.toAbsolutePath());
        } catch (IOException e) {
            throw new UncheckedIOException("Unable to generate Brewright report", e);
        }
    }

    private void addTestCase(TestIdentifier testIdentifier, TestStatus status, double timeSeconds, String message) {
        TestCaseResult result = new TestCaseResult(
                className(testIdentifier),
                testName(testIdentifier),
                timeSeconds,
                status,
                message
        );
        synchronized (testCases) {
            testCases.add(result);
        }
    }

    private TestReport buildReport() {
        Map<String, List<TestCaseResult>> casesByClass = new LinkedHashMap<>();
        synchronized (testCases) {
            testCases.stream()
                    .sorted(Comparator.comparing(TestCaseResult::className).thenComparing(TestCaseResult::name))
                    .forEach(testCase -> casesByClass
                            .computeIfAbsent(testCase.className(), ignored -> new ArrayList<>())
                            .add(testCase));
        }

        List<TestSuiteResult> suites = casesByClass.entrySet().stream()
                .map(entry -> testSuite(entry.getKey(), entry.getValue()))
                .toList();
        return new TestReport(suites);
    }

    private TestSuiteResult testSuite(String name, List<TestCaseResult> cases) {
        int failures = count(cases, TestStatus.FAILED);
        int errors = count(cases, TestStatus.ERROR);
        int skipped = count(cases, TestStatus.SKIPPED);
        double timeSeconds = cases.stream().mapToDouble(TestCaseResult::timeSeconds).sum();
        return new TestSuiteResult(name, cases.size(), failures, errors, skipped, timeSeconds, List.copyOf(cases));
    }

    private int count(List<TestCaseResult> cases, TestStatus status) {
        return (int) cases.stream().filter(testCase -> testCase.status() == status).count();
    }

    private double elapsedSeconds(TestIdentifier testIdentifier) {
        Long started = startedAtNanos.remove(testIdentifier.getUniqueId());
        if (started == null) {
            return 0.0;
        }
        return (System.nanoTime() - started) / 1_000_000_000.0;
    }

    private String className(TestIdentifier testIdentifier) {
        Optional<TestSource> source = testIdentifier.getSource();
        if (source.isPresent()) {
            TestSource testSource = source.get();
            if (testSource instanceof MethodSource methodSource) {
                return methodSource.getClassName();
            }
            if (testSource instanceof ClassSource classSource) {
                return classSource.getClassName();
            }
        }

        if (testPlan != null) {
            Optional<TestIdentifier> parent = testPlan.getParent(testIdentifier);
            while (parent.isPresent()) {
                TestIdentifier parentIdentifier = parent.get();
                Optional<String> parentClassName = classNameFromSource(parentIdentifier);
                if (parentClassName.isPresent()) {
                    return parentClassName.get();
                }
                parent = testPlan.getParent(parentIdentifier);
            }
        }

        return testIdentifier.getLegacyReportingName();
    }

    private Optional<String> classNameFromSource(TestIdentifier testIdentifier) {
        return testIdentifier.getSource().flatMap(source -> {
            if (source instanceof MethodSource methodSource) {
                return Optional.of(methodSource.getClassName());
            }
            if (source instanceof ClassSource classSource) {
                return Optional.of(classSource.getClassName());
            }
            return Optional.empty();
        });
    }

    private String testName(TestIdentifier testIdentifier) {
        return testIdentifier.getDisplayName();
    }

    private String diagnosticMessage(TestExecutionResult testExecutionResult) {
        return testExecutionResult.getThrowable()
                .map(throwable -> {
                    String message = throwable.getMessage();
                    return message == null || message.isBlank()
                            ? throwable.getClass().getName()
                            : message;
                })
                .orElse("");
    }

    private boolean isEnabled() {
        return Boolean.parseBoolean(System.getProperty(ENABLED_PROPERTY, "true"));
    }

    private Path outputFile() {
        String configuredOutput = System.getProperty(OUTPUT_PROPERTY);
        if (configuredOutput != null && !configuredOutput.isBlank()) {
            return Path.of(configuredOutput);
        }
        return SurefireXmlReporter.defaultOutputFile();
    }
}
