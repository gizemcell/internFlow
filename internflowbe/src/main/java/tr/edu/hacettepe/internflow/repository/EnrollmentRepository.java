package tr.edu.hacettepe.internflow.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import tr.edu.hacettepe.internflow.entity.Course;
import tr.edu.hacettepe.internflow.entity.Enrollment;
import tr.edu.hacettepe.internflow.entity.Semester;
import tr.edu.hacettepe.internflow.entity.Student;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface EnrollmentRepository extends JpaRepository<Enrollment, Long> {

    // 1. Find all enrollments for a specific student
    // (Assuming your Student entity uses UUID for its ID)
    List<Enrollment> findByStudentId(UUID studentId);

    // 2. Find all enrollments for a specific course
    // (Assuming your Course entity uses Long for its ID)
    List<Enrollment> findByCourseId(Long courseId);

    // 3. Find a specific enrollment record by student and course
    Optional<Enrollment> findByStudentIdAndCourseId(UUID studentId, Long courseId);

    // 4. CRITICAL FOR CSV UPLOAD: Check if a student is already enrolled
    // Use this in your EnrollmentService to prevent duplicate enrollments!
    boolean existsByStudentIdAndCourseId(UUID studentId, Long courseId);

    long countBySemesterId(UUID semesterId);
    boolean existsByStudentAndCourseAndSemester(Student student, Course course, Semester semester);
}