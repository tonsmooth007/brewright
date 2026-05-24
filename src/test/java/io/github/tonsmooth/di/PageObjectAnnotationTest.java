package io.github.tonsmooth.di;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

import static org.junit.jupiter.api.Assertions.*;

@DisplayName("PageObject annotation")
class PageObjectAnnotationTest {

    @Test
    @DisplayName("@PageObject is retained at RUNTIME")
    void pageObject_hasRuntimeRetention() {
        Retention retention = PageObject.class.getAnnotation(Retention.class);
        assertNotNull(retention, "@PageObject must declare @Retention");
        assertEquals(RetentionPolicy.RUNTIME, retention.value());
    }

    @Test
    @DisplayName("@PageObject targets TYPE only")
    void pageObject_targetsTypeOnly() {
        Target target = PageObject.class.getAnnotation(Target.class);
        assertNotNull(target, "@PageObject must declare @Target");
        assertArrayEquals(new ElementType[]{ElementType.TYPE}, target.value());
    }

    @Test
    @DisplayName("@PageObject is @Documented")
    void pageObject_isDocumented() {
        assertNotNull(PageObject.class.getAnnotation(java.lang.annotation.Documented.class),
                "@PageObject should be @Documented");
    }

    @Test
    @DisplayName("A class annotated with @PageObject is detected via reflection")
    void pageObject_annotatedClass_isDetectedViaReflection() {
        assertTrue(SampleAnnotatedPage.class.isAnnotationPresent(PageObject.class));
    }

    @Test
    @DisplayName("A class without @PageObject is not detected")
    void pageObject_unannotatedClass_isNotDetected() {
        assertFalse(PageObjectAnnotationTest.class.isAnnotationPresent(PageObject.class));
    }

    // ------------------------------------------------------------------ helper

    @PageObject
    private static class SampleAnnotatedPage {
    }
}

