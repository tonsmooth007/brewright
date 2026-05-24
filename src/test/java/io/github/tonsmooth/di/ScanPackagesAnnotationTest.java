package io.github.tonsmooth.di;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.lang.annotation.*;

import static org.junit.jupiter.api.Assertions.*;

@DisplayName("ScanPackages annotation")
class ScanPackagesAnnotationTest {

    @Test
    @DisplayName("@ScanPackages is retained at RUNTIME")
    void scanPackages_hasRuntimeRetention() {
        Retention retention = ScanPackages.class.getAnnotation(Retention.class);
        assertNotNull(retention, "@ScanPackages must declare @Retention");
        assertEquals(RetentionPolicy.RUNTIME, retention.value());
    }

    @Test
    @DisplayName("@ScanPackages targets TYPE only")
    void scanPackages_targetsTypeOnly() {
        Target target = ScanPackages.class.getAnnotation(Target.class);
        assertNotNull(target, "@ScanPackages must declare @Target");
        assertArrayEquals(new ElementType[]{ElementType.TYPE}, target.value());
    }

    @Test
    @DisplayName("@ScanPackages is @Inherited")
    void scanPackages_isInherited() {
        assertNotNull(ScanPackages.class.getAnnotation(Inherited.class),
                "@ScanPackages should be @Inherited so subclasses pick it up");
    }

    @Test
    @DisplayName("@ScanPackages is @Documented")
    void scanPackages_isDocumented() {
        assertNotNull(ScanPackages.class.getAnnotation(java.lang.annotation.Documented.class),
                "@ScanPackages should be @Documented");
    }

    @Test
    @DisplayName("A class annotated with @ScanPackages exposes its package values")
    void scanPackages_annotatedClass_exposesValues() {
        ScanPackages annotation = BaseTestStub.class.getAnnotation(ScanPackages.class);
        assertNotNull(annotation);
        assertArrayEquals(new String[]{"com.example.pages"}, annotation.value());
    }

    @Test
    @DisplayName("@ScanPackages is inherited by a subclass")
    void scanPackages_isInherited_bySubclass() {
        // ScanPackages is @Inherited, so the annotation should be visible on subclasses
        ScanPackages annotation = SubTestStub.class.getAnnotation(ScanPackages.class);
        assertNotNull(annotation, "@ScanPackages should be inherited by SubTestStub");
        assertArrayEquals(new String[]{"com.example.pages"}, annotation.value());
    }

    @Test
    @DisplayName("@ScanPackages supports multiple package values")
    void scanPackages_multiplePackages_areStoredCorrectly() {
        ScanPackages annotation = MultiPackageStub.class.getAnnotation(ScanPackages.class);
        assertNotNull(annotation);
        assertArrayEquals(new String[]{"pkg.a", "pkg.b", "pkg.c"}, annotation.value());
    }

    // ------------------------------------------------------------------ helpers

    @ScanPackages("com.example.pages")
    private static class BaseTestStub {
    }

    /** Subclass that should inherit @ScanPackages from BaseTestStub. */
    private static class SubTestStub extends BaseTestStub {
    }

    @ScanPackages({"pkg.a", "pkg.b", "pkg.c"})
    private static class MultiPackageStub {
    }
}

