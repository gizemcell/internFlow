package tr.edu.hacettepe.internflow.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tr.edu.hacettepe.internflow.entity.Course;
import tr.edu.hacettepe.internflow.repository.CourseRepository;

import java.util.List;

@Service
public class CourseService {

    private final CourseRepository courseRepository;

    public CourseService(CourseRepository courseRepository) {
        this.courseRepository = courseRepository;
    }

    @Transactional
    public Course createCourse(Course course) {
        // Optional: Ensure course codes are always saved in uppercase
        if (course.getCourseCode() != null) {
            course.setCourseCode(course.getCourseCode().toUpperCase());
        }
        return courseRepository.save(course);
    }

    public Course getCourseById(Long id) {
        return courseRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Course not found with ID: " + id));
    }

    public Course getCourseByCode(String courseCode) {
        return courseRepository.findByCourseCode(courseCode.toUpperCase())
                .orElseThrow(() -> new IllegalArgumentException("Course not found with code: " + courseCode));
    }

    public List<Course> getAllCourses() {
        return courseRepository.findAll();
    }

    @Transactional
    public Course updateCourse(Long id, String newCourseCode) {
        Course course = getCourseById(id);
        course.setCourseCode(newCourseCode.toUpperCase());
        return courseRepository.save(course);
    }

    @Transactional
    public void deleteCourse(Long id) {
        if (!courseRepository.existsById(id)) {
            throw new IllegalArgumentException("Course not found with ID: " + id);
        }
        courseRepository.deleteById(id);
    }
}