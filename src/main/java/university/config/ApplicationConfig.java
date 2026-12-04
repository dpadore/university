package university.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;
import java.util.Properties;
import java.util.Set;

public class ApplicationConfig {

    private static final Logger log = LoggerFactory.getLogger(ApplicationConfig.class);
    private static final Set<String> ALLOWED_ENVS = Set.of("dev", "test");

    private final String environment;
    private final int maxGroupStudents;
    private final int maxStudentCourses;

    public ApplicationConfig(String environment, int maxGroupStudents, int maxStudentCourses) {
        validateEnvironment(environment);
        validatePositive(maxGroupStudents, "max.group.students");
        validatePositive(maxStudentCourses, "max.student.courses");
        this.environment = environment.trim().toLowerCase(Locale.ROOT);
        this.maxGroupStudents = maxGroupStudents;
        this.maxStudentCourses = maxStudentCourses;
    }

    public static ApplicationConfig loadFromSystemOrEnv() {
        String configPath = System.getProperty("app.config");
        String sourceType = "system property (-Dapp.config)";

        if (configPath == null || configPath.isBlank()) {
            configPath = System.getenv("APP_CONFIG");
            sourceType = "environment variable (APP_CONFIG)";
        }

        if (configPath == null || configPath.isBlank()) {
            log.error("Не задан путь к файлу конфигурации (ни -Dapp.config, ни APP_CONFIG)");
            throw new IllegalArgumentException(
                    "Configuration path is missing: set -Dapp.config or APP_CONFIG");
        }

        log.info("Загрузка конфигурации из {} ({})", configPath, sourceType);
        return loadFromFile(Path.of(configPath));
    }

    public static ApplicationConfig loadFromFile(Path path) {
        if (path == null) {
            throw new IllegalArgumentException("Configuration file path must not be null");
        }
        if (!Files.exists(path) || !Files.isRegularFile(path)) {
            log.error("Файл конфигурации не найден: {}", path.toAbsolutePath());
            throw new IllegalArgumentException(
                    "Configuration file does not exist: " + path.toAbsolutePath());
        }

        Properties props = new Properties();
        try (InputStream input = Files.newInputStream(path)) {
            props.load(input);
        } catch (IOException ex) {
            log.error("Ошибка чтения файла конфигурации {}: {}", path, ex.getMessage());
            throw new IllegalStateException(
                    "Failed to read configuration file: " + path, ex);
        }

        String env = requireNonBlank(props, "app.environment");
        int groupLimit = parsePositiveInt(props, "max.group.students");
        int courseLimit = parsePositiveInt(props, "max.student.courses");

        ApplicationConfig config = new ApplicationConfig(env, groupLimit, courseLimit);
        log.info("Конфигурация загружена: env={}, maxGroupStudents={}, maxStudentCourses={}",
                config.environment, config.maxGroupStudents, config.maxStudentCourses);
        return config;
    }

    private static String requireNonBlank(Properties props, String key) {
        String value = props.getProperty(key);
        if (value == null || value.isBlank()) {
            log.error("Отсутствует или пуст обязательный параметр: {}", key);
            throw new IllegalArgumentException(
                    "Missing or blank required property: " + key);
        }
        return value.trim();
    }

    private static int parsePositiveInt(Properties props, String key) {
        String raw = requireNonBlank(props, key);
        try {
            int parsed = Integer.parseInt(raw);
            validatePositive(parsed, key);
            return parsed;
        } catch (NumberFormatException ex) {
            log.error("Параметр {} должен быть целым числом, получено: '{}'", key, raw);
            throw new IllegalArgumentException(
                    "Property '" + key + "' must be a valid integer, got: '" + raw + "'", ex);
        }
    }

    private static void validatePositive(int value, String key) {
        if (value <= 0) {
            log.error("Параметр {} должен быть больше 0, получено: {}", key, value);
            throw new IllegalArgumentException(
                    "Property '" + key + "' must be positive (> 0), got: " + value);
        }
    }

    private static void validateEnvironment(String env) {
        if (env == null || env.isBlank()) {
            throw new IllegalArgumentException("Property 'app.environment' is required");
        }
        String normalized = env.trim().toLowerCase(Locale.ROOT);
        if (!ALLOWED_ENVS.contains(normalized)) {
            log.error("Неподдерживаемое окружение: '{}'. Допустимые: {}", env, ALLOWED_ENVS);
            throw new IllegalArgumentException(
                    "Unsupported environment '" + env + "'. Allowed: " + ALLOWED_ENVS);
        }
    }

    public String getEnvironment() {
        return environment;
    }

    public int getMaxGroupStudents() {
        return maxGroupStudents;
    }

    public int getMaxStudentCourses() {
        return maxStudentCourses;
    }
    public static ApplicationConfig defaultDevConfig() {
        return new ApplicationConfig("dev", 2, 2);
    }
}