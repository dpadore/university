package university.service;

import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import university.config.ApplicationConfig;
import university.model.Course;
import university.model.Enrollment;
import university.model.Student;
import university.repository.CourseRepository;

import java.util.List;
import java.util.Objects;

public class UniversityService {

    private static final Logger logger = LoggerFactory.getLogger(UniversityService.class);
    private final CourseRepository repository;
    private final ApplicationConfig config;
    private final String recordSecret;
    private final Counter enrollmentsTotalCounter;
    private final Counter enrollmentsSuccessCounter;
    private final Counter enrollmentsDuplicateCounter;
    private final Counter enrollmentsErrorCounter;

    public UniversityService(CourseRepository repository) {
        this(repository, new SimpleMeterRegistry(), ApplicationConfig.defaultDevConfig(), null);
    }

    public UniversityService(CourseRepository repository, MeterRegistry registry) {
        this(repository, registry, ApplicationConfig.defaultDevConfig(), null);
    }

    public UniversityService(
            CourseRepository repository,
            MeterRegistry registry,
            ApplicationConfig config,
            String recordSecret
    ) {
        this.repository = Objects.requireNonNull(repository, "repository must not be null");
        this.config = Objects.requireNonNull(config, "config must not be null");
        this.recordSecret = recordSecret;
        this.enrollmentsTotalCounter = Counter.builder("university_enrollments_total")
                .description("Total number of student course enrollment attempts")
                .register(registry);
        this.enrollmentsSuccessCounter = Counter.builder("university_enrollments_success_total")
                .description("Number of successful student course enrollments")
                .register(registry);
        this.enrollmentsDuplicateCounter = Counter.builder("university_enrollments_duplicate_total")
                .description("Number of duplicate course enrollment attempts")
                .register(registry);
        this.enrollmentsErrorCounter = Counter.builder("university_enrollments_errors_total")
                .description("Number of failed or duplicate enrollment operations")
                .register(registry);

        logger.info("UniversityService инициализирован: env={}, maxGroupStudents={}, maxStudentCourses={}",
                this.config.getEnvironment(),
                this.config.getMaxGroupStudents(),
                this.config.getMaxStudentCourses());
    }

    public Enrollment enrollStudent(Student student, Course course) {
        enrollmentsTotalCounter.increment();

        if (student == null || course == null) {
            enrollmentsErrorCounter.increment();
            logger.error("Ошибка операции записи: передан пустой объект студента или дисциплины");
            throw new IllegalArgumentException("Студент и дисциплина не могут быть null");
        }

        if (repository.existsEnrollment(student, course)) {
            enrollmentsDuplicateCounter.increment();
            enrollmentsErrorCounter.increment();
            logger.warn("Студент '{}' уже записан на дисциплину '{}'",
                    student.getName(), course.getTitle());
            throw new IllegalArgumentException(
                    "Студент " + student.getName() + " уже записан на курс " + course.getTitle()
            );
        }

        long currentGroupSize = repository.findAllEnrollments().stream()
                .filter(e -> e.getCourse().getId().equals(course.getId()))
                .count();
        if (currentGroupSize >= config.getMaxGroupStudents()) {
            enrollmentsErrorCounter.increment();
            logger.warn("Превышен лимит студентов в группе по дисциплине '{}' (лимит: {})",
                    course.getTitle(), config.getMaxGroupStudents());
            throw new IllegalArgumentException(
                    "Достигнут лимит студентов (" + config.getMaxGroupStudents()
                            + ") для дисциплины " + course.getTitle()
            );
        }

        long currentStudentCourses = repository.findAllEnrollments().stream()
                .filter(e -> e.getStudent().getId().equals(student.getId()))
                .count();
        if (currentStudentCourses >= config.getMaxStudentCourses()) {
            enrollmentsErrorCounter.increment();
            logger.warn("Превышен лимит дисциплин у студента '{}' (лимит: {})",
                    student.getName(), config.getMaxStudentCourses());
            throw new IllegalArgumentException(
                    "Достигнут лимит дисциплин (" + config.getMaxStudentCourses()
                            + ") для студента " + student.getName()
            );
        }

        Enrollment enrollment = new Enrollment(student, course);

        repository.saveEnrollment(enrollment);
        enrollmentsSuccessCounter.increment();
        logger.info("Студент '{}' успешно записан на дисциплину '{}'",
                student.getName(), course.getTitle());

        return enrollment;
    }

    public void updateEnrollmentRecord(String providedSecret, String studentId, String courseId) {
        if (recordSecret == null || recordSecret.isBlank()
                || providedSecret == null || !recordSecret.equals(providedSecret)) {
            enrollmentsErrorCounter.increment();
            logger.warn("Отклонён доступ к изменению учебной записи: studentId={}, courseId={}",
                    studentId, courseId);
            throw new SecurityException("Неверный или отсутствующий ключ доступа к учебной записи");
        }
        logger.info("Изменение учебной записи подтверждено: studentId={}, courseId={}",
                studentId, courseId);
    }

    public ApplicationConfig getConfig() {
        return config;
    }

    public List<Course> getCoursesForStudent(Student student) {
        return repository.findAllEnrollments().stream()
                .filter(e -> e.getStudent().getId().equals(student.getId()))
                .map(Enrollment::getCourse)
                .toList();
    }
}