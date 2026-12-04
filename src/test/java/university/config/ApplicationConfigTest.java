package university.config;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class ApplicationConfigTest {

    @TempDir
    Path tempDir;

    @Test
    void shouldLoadValidDevAndTestConfigs() throws Exception {
        Path devFile = tempDir.resolve("dev.properties");
        Files.writeString(devFile, """
                app.environment=dev
                max.group.students=2
                max.student.courses=2
                """);

        ApplicationConfig devConfig = ApplicationConfig.loadFromFile(devFile);
        assertEquals("dev", devConfig.getEnvironment());
        assertEquals(2, devConfig.getMaxGroupStudents());
        assertEquals(2, devConfig.getMaxStudentCourses());

        Path testFile = tempDir.resolve("test.properties");
        Files.writeString(testFile, """
                app.environment=test
                max.group.students=5
                max.student.courses=4
                """);

        ApplicationConfig testConfig = ApplicationConfig.loadFromFile(testFile);
        assertEquals("test", testConfig.getEnvironment());
        assertEquals(5, testConfig.getMaxGroupStudents());
        assertEquals(4, testConfig.getMaxStudentCourses());
    }

    @Test
    void shouldFailOnZeroOrNegativeLimits() throws Exception {
        Path badFile = tempDir.resolve("bad-limit.properties");
        Files.writeString(badFile, """
                app.environment=dev
                max.group.students=0
                max.student.courses=2
                """);

        assertThrows(IllegalArgumentException.class, () -> ApplicationConfig.loadFromFile(badFile));
    }

    @Test
    void shouldFailOnNonNumericOrMissingProperty() throws Exception {
        Path badFile = tempDir.resolve("invalid.properties");
        Files.writeString(badFile, """
                app.environment=dev
                max.group.students=abc
                """);

        assertThrows(IllegalArgumentException.class, () -> ApplicationConfig.loadFromFile(badFile));
    }

    @Test
    void shouldFailOnMissingFile() {
        Path missing = tempDir.resolve("does-not-exist.properties");
        assertThrows(IllegalArgumentException.class, () -> ApplicationConfig.loadFromFile(missing));
    }
}