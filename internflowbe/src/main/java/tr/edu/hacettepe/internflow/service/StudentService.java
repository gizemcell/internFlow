package tr.edu.hacettepe.internflow.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tr.edu.hacettepe.internflow.dto.GraduationEligibilityDTO;
import tr.edu.hacettepe.internflow.entity.Internship;
import tr.edu.hacettepe.internflow.entity.Student;
import tr.edu.hacettepe.internflow.repository.StudentRepository;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
public class StudentService {

    private final StudentRepository studentRepository;

    public StudentService(StudentRepository studentRepository) {
        this.studentRepository = studentRepository;
    }

    @Transactional
    public Student createStudent(Student student) {
        // Architect's Note: Passwords should be hashed here if created manually!
        return studentRepository.save(student);
    }

    public Student getStudentById(UUID id) {
        return studentRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Student not found with ID: " + id));
    }

    public Student getStudentByStudentNumber(Long studentNumber) {
        return studentRepository.findByStudentNumber(studentNumber)
                .orElseThrow(() -> new IllegalArgumentException("Student not found with Student Number: " + studentNumber));
    }

    public List<Student> getAllStudents() {
        return studentRepository.findAll();
    }

    @Transactional
    public Student updateStudent(UUID id, Student updatedData) {
        Student existingStudent = getStudentById(id);

        // Update specific student fields
        existingStudent.setStudentNumber(updatedData.getStudentNumber());

        // Update fields inherited from the User class (if they are provided)
        // existingStudent.setName(updatedData.getName());
        // existingStudent.setSurname(updatedData.getSurname());

        return studentRepository.save(existingStudent);
    }

    @Transactional
    public void deleteStudent(UUID id) {
        if (!studentRepository.existsById(id)) {
            throw new IllegalArgumentException("Student not found with ID: " + id);
        }
        // Because of cascade = CascadeType.ALL and orphanRemoval = true,
        // deleting the student will automatically delete all their enrollments and internships!
        studentRepository.deleteById(id);
    }

    public GraduationEligibilityDTO calculateGraduationEligibility(Long studentId) {
        Student student = studentRepository.findByStudentNumber(studentId)
                .orElseThrow(() -> new IllegalArgumentException("Student not found"));

        List<Internship> approvedInternships = student.getInternships().stream()
                .filter(i -> "COMPLETED".equals(i.getStatus().name()))
                .toList();

        List<GraduationEligibilityDTO.EligibilityRuleResult> rules = new ArrayList<>();

        int totalDays = approvedInternships.stream()
                .mapToInt(Internship::getWorkingDayCount)
                .sum();

        boolean daysPassed = totalDays >= 60;
        rules.add(new GraduationEligibilityDTO.EligibilityRuleResult(
                "Total 60 Days Requirement",
                daysPassed,
                daysPassed ? "Completed " + totalDays + " days." : "Currently " + totalDays + "/60 days completed."
        ));

        boolean hasMultidisciplinary = approvedInternships.stream()
                .flatMap(i -> i.getReports().stream())
                .flatMap(r -> r.getReportSections().stream())
                .anyMatch(rs -> "C.2.1".equals(rs.getSection().getSectionNumber()) &&
                        rs.getContent() != null && !rs.getContent().trim().isEmpty());

        rules.add(new GraduationEligibilityDTO.EligibilityRuleResult(
                "Multi-disciplinary Focus",
                hasMultidisciplinary,
                hasMultidisciplinary ? "Satisfied in your internship history." : "No multi-disciplinary work detected in evaluation forms."
        ));

        Set<String> completedCourseCodes = approvedInternships.stream()
                .map(i -> i.getCourse().getCourseCode().toUpperCase().trim())
                .collect(Collectors.toSet());

        boolean isAinStudent = completedCourseCodes.contains("AIN300") || completedCourseCodes.contains("AIN400");

        String course1 = isAinStudent ? "AIN300" : "BBM325";
        String course2 = isAinStudent ? "AIN400" : "BBM425";

        boolean hasCourse1 = completedCourseCodes.contains(course1);
        boolean hasCourse2 = completedCourseCodes.contains(course2);

        rules.add(new GraduationEligibilityDTO.EligibilityRuleResult(
                "First Course Verification (" + course1 + ")",
                hasCourse1,
                hasCourse1 ? course1 + " internship registered and verified." : "Missing registered internship for " + course1 + "."
        ));

        rules.add(new GraduationEligibilityDTO.EligibilityRuleResult(
                "Second Course Verification (" + course2 + ")",
                hasCourse2,
                hasCourse2 ? course2 + " internship registered and verified." : "Missing registered internship for " + course2 + "."
        ));

        boolean isEligible = rules.stream().allMatch(GraduationEligibilityDTO.EligibilityRuleResult::isPassed);

        return GraduationEligibilityDTO.builder()
                .eligibleForGraduation(isEligible)
                .rules(rules)
                .build();
    }
}