package tr.edu.hacettepe.internflow.controller;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import tr.edu.hacettepe.internflow.service.EnrollmentService;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/enrollments")
public class EnrollmentController {

    private final EnrollmentService enrollmentService;

    public EnrollmentController(EnrollmentService enrollmentService) {
        this.enrollmentService = enrollmentService;
    }

    @PostMapping("/upload")
    public ResponseEntity<String> uploadStudents(
            @RequestParam("file") MultipartFile file,
            @RequestParam("courseCode") String courseCode,
            @RequestParam("semesterId") UUID semesterId) {
        try {
            enrollmentService.processStudentFile(file, courseCode, semesterId);
            return ResponseEntity.ok("Students uploaded successfully.");
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(e.getMessage());
        }
    }

    @GetMapping("/student/{studentId}/courses")
    public ResponseEntity<java.util.List<String>> getEnrolledCourses(@PathVariable UUID studentId) {
        return ResponseEntity.ok(enrollmentService.getEnrolledCoursesForStudent(studentId));
    }
}