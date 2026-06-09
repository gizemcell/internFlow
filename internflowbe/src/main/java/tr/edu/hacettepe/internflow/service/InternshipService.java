package tr.edu.hacettepe.internflow.service;

import jakarta.persistence.criteria.Join;
import jakarta.persistence.criteria.JoinType;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tr.edu.hacettepe.internflow.dto.InternshipResponseDTO;
import tr.edu.hacettepe.internflow.entity.Internship;
import tr.edu.hacettepe.internflow.entity.enums.InternshipStatus;
import tr.edu.hacettepe.internflow.dto.CoordinatorStudentRecordDTO;
import tr.edu.hacettepe.internflow.dto.CoordinatorStudentPageDTO;
import tr.edu.hacettepe.internflow.entity.Report;
import tr.edu.hacettepe.internflow.entity.enums.ReportType;
import tr.edu.hacettepe.internflow.repository.InternshipRepository;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import lombok.RequiredArgsConstructor;
import tr.edu.hacettepe.internflow.entity.Student;
import tr.edu.hacettepe.internflow.entity.Course;
import tr.edu.hacettepe.internflow.entity.Semester;
import tr.edu.hacettepe.internflow.entity.Company;
import tr.edu.hacettepe.internflow.entity.Supervisor;
import tr.edu.hacettepe.internflow.entity.base.User;
import tr.edu.hacettepe.internflow.entity.enums.UserRole;
import tr.edu.hacettepe.internflow.repository.StudentRepository;
import tr.edu.hacettepe.internflow.repository.CourseRepository;
import tr.edu.hacettepe.internflow.repository.SemesterRepository;
import tr.edu.hacettepe.internflow.repository.EnrollmentRepository;
import tr.edu.hacettepe.internflow.repository.CompanyRepository;
import tr.edu.hacettepe.internflow.repository.SupervisorRepository;
import tr.edu.hacettepe.internflow.repository.UserRepository;
import tr.edu.hacettepe.internflow.dto.InternshipStartRequestDTO;

import java.time.LocalDate;

@Service
@RequiredArgsConstructor
public class InternshipService {

    private final InternshipRepository internshipRepository;
    private final StudentRepository studentRepository;
    private final CourseRepository courseRepository;
    private final SemesterRepository semesterRepository;
    private final EnrollmentRepository enrollmentRepository;
    private final CompanyRepository companyRepository;
    private final SupervisorRepository supervisorRepository;
    private final UserRepository userRepository;
    private final SupervisorService supervisorService;
    private final NotificationService notificationService;

    @Transactional
    public Internship createInternship(Internship internship) {
        // In a real scenario, you would set the initial status here
        if (internship.getStatus() == null) {
            internship.setStatus(InternshipStatus.PENDING); // Assuming PENDING is an enum value
        }
        return internshipRepository.save(internship);
    }

    @Transactional
    public Internship startInternship(InternshipStartRequestDTO requestDTO) {
        // 1. Validate fields
        if (requestDTO.getCourseCode() == null || requestDTO.getCourseCode().isBlank()) {
            throw new IllegalArgumentException("Course code is required.");
        }
        if (requestDTO.getStartDate() == null || requestDTO.getEndDate() == null) {
            throw new IllegalArgumentException("Start date and end date are required.");
        }
        if (requestDTO.getStartDate().isAfter(requestDTO.getEndDate())) {
            throw new IllegalArgumentException("Start date must be before end date.");
        }
        if (requestDTO.getWorkingDayCount() == null || requestDTO.getWorkingDayCount() < 20 || requestDTO.getWorkingDayCount() > 40) {
            throw new IllegalArgumentException("Working day count must be between 20 and 40.");
        }

        // 2. Get student
        Student student = studentRepository.findById(requestDTO.getStudentId())
                .orElseThrow(() -> new IllegalArgumentException("Student not found"));

        // 3. Get course
        Course course = courseRepository.findByCourseCode(requestDTO.getCourseCode())
                .orElseThrow(() -> new IllegalArgumentException("Course not found: " + requestDTO.getCourseCode()));

        // 4. Get active semester
        List<Semester> activeSemesters = semesterRepository.findByIsActiveTrue();
        if (activeSemesters.isEmpty()) {
            throw new IllegalStateException("No active semester found.");
        }
        Semester currentSemester = activeSemesters.get(0);

        // 5. Check enrollment
        boolean isEnrolled = enrollmentRepository.existsByStudentIdAndCourseId(student.getId(), course.getId());
        if (!isEnrolled) {
            throw new IllegalArgumentException("You are not enrolled in the selected internship course for this term.");
        }

        // 6. Handle company and supervisor
        Company company = companyRepository.findByCompanyName(requestDTO.getCompanyName())
                .orElseGet(() -> {
                    Company newCompany = new Company();
                    newCompany.setCompanyName(requestDTO.getCompanyName());
                    return companyRepository.save(newCompany);
                });

        Supervisor supervisor = null;
        java.util.Optional<User> optionalUser = userRepository.findByEmail(requestDTO.getSupervisorEmail());
        if (optionalUser.isPresent()) {
            User user = optionalUser.get();
            if (user instanceof Supervisor) {
                supervisor = (Supervisor) user;
            } else {
                throw new IllegalArgumentException("User with this email already exists but is not a supervisor.");
            }
        } else {
            supervisor = new Supervisor();
            supervisor.setEmail(requestDTO.getSupervisorEmail());
            supervisor.setFirstName(requestDTO.getSupervisorFirstName() != null ? requestDTO.getSupervisorFirstName() : "Supervisor");
            supervisor.setLastName(requestDTO.getSupervisorLastName() != null ? requestDTO.getSupervisorLastName() : "");
            supervisor.setPassword("temp_password"); // Temporary password
            supervisor.setRole(UserRole.SUPERVISOR);
            supervisor.setCompany(company);
            supervisor = supervisorRepository.save(supervisor);
        }

        supervisorService.generateAndSendMagicLink(supervisor);

        // 7. Create internship
        Internship internship = new Internship();
        internship.setStudent(student);
        internship.setCourse(course);
        internship.setSemester(currentSemester);
        internship.setSupervisor(supervisor);
        internship.setStartDate(requestDTO.getStartDate());
        internship.setEndDate(requestDTO.getEndDate());
        internship.setWorkingDayCount(requestDTO.getWorkingDayCount());
        internship.setStatus(InternshipStatus.PENDING);
        if (requestDTO.getField() != null) {
            internship.setField(requestDTO.getField());
        } else {
            internship.setField(tr.edu.hacettepe.internflow.entity.enums.InternshipField.OTHER);
        }

        Internship savedInternship = internshipRepository.save(internship);
        notificationService.notifyStudentInternshipStatusChange(savedInternship, InternshipStatus.PENDING);
        notificationService.notifySupervisorInternshipAssigned(savedInternship);
        return savedInternship;
    }

    public Internship getInternshipById(UUID id) {
        return internshipRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Internship not found with ID: " + id));
    }

    public List<Internship> getAllInternships() {
        return internshipRepository.findAll();
    }

    public List<InternshipResponseDTO> getInternshipsByStudentId(UUID studentId) {
        List<Internship> internships = internshipRepository.findByStudentId(studentId);

        List<InternshipResponseDTO> dtos = new ArrayList<>();
        for (Internship i : internships) {
            InternshipResponseDTO dto = new InternshipResponseDTO();
            dto.setId(i.getId());
            dto.setStartDate(i.getStartDate());
            dto.setEndDate(i.getEndDate());
            dto.setStatus(i.getStatus().name());
            dto.setCompanyName(i.getSupervisor().getCompany().getCompanyName());
            dto.setStudentName(i.getStudent().getFirstName() + " " + i.getStudent().getLastName());
            dto.setCourseCode(i.getCourse() != null ? i.getCourse().getCourseCode() : "N/A");
            dtos.add(dto);
        }
        return dtos;
    }

    public List<InternshipResponseDTO> getInternshipsBySupervisorId(UUID supervisorId) {
        List<Internship> internships = internshipRepository.findBySupervisorId(supervisorId);

        List<InternshipResponseDTO> dtos = new ArrayList<>();
        for (Internship i : internships) {
            InternshipResponseDTO dto = new InternshipResponseDTO();
            dto.setId(i.getId());
            dto.setStartDate(i.getStartDate());
            dto.setEndDate(i.getEndDate());
            dto.setStatus(i.getStatus().name());
            dto.setCompanyName(i.getSupervisor().getCompany().getCompanyName());
            dto.setStudentName(i.getStudent().getFirstName() + " " + i.getStudent().getLastName());
            dto.setCourseCode(i.getCourse() != null ? i.getCourse().getCourseCode() : "N/A");
            dtos.add(dto);
        }
        return dtos;
    }

    public List<CoordinatorStudentRecordDTO> getCoordinatorStudentRecords() {
        List<Internship> internships = internshipRepository.findAll();
        List<CoordinatorStudentRecordDTO> dtos = new ArrayList<>();

        for (Internship i : internships) {
            dtos.add(mapToCoordinatorStudentRecordDTO(i));
        }
        return dtos;
    }

    public CoordinatorStudentPageDTO getCoordinatorStudentRecordsPaged(
            int page, int size, String search, List<String> courseCodes) {

        Specification<Internship> spec = buildCoordinatorSpec(search, courseCodes);
        Page<Internship> result = internshipRepository.findAll(spec, PageRequest.of(page, size));

        List<CoordinatorStudentRecordDTO> content = new ArrayList<>();
        for (Internship i : result.getContent()) {
            content.add(mapToCoordinatorStudentRecordDTO(i));
        }

        return CoordinatorStudentPageDTO.builder()
                .content(content)
                .currentPage(result.getNumber())
                .pageSize(result.getSize())
                .totalElements(result.getTotalElements())
                .totalPages(result.getTotalPages())
                .build();
    }

    private Specification<Internship> buildCoordinatorSpec(String search, List<String> courseCodes) {
        return (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();

            if (search != null && !search.isBlank()) {
                String pattern = "%" + search.toLowerCase() + "%";
                Join<?, ?> student = root.join("student", JoinType.LEFT);

                Predicate firstNameMatch = cb.like(cb.lower(student.get("firstName")), pattern);
                Predicate lastNameMatch = cb.like(cb.lower(student.get("lastName")), pattern);
                Predicate fullNameMatch = cb.like(
                        cb.lower(cb.concat(cb.concat(student.get("firstName"), " "), student.get("lastName"))),
                        pattern
                );
                Predicate emailMatch = cb.like(cb.lower(student.get("email")), pattern);
                Predicate studentNumberMatch = cb.like(
                        cb.toString(student.get("studentNumber")), "%" + search + "%"
                );

                predicates.add(cb.or(firstNameMatch, lastNameMatch, fullNameMatch, emailMatch, studentNumberMatch));
            }

            if (courseCodes != null && !courseCodes.isEmpty()) {
                Join<?, ?> course = root.join("course", JoinType.LEFT);
                predicates.add(course.get("courseCode").in(courseCodes));
            }

            return predicates.isEmpty() ? cb.conjunction() : cb.and(predicates.toArray(new Predicate[0]));
        };
    }

    private CoordinatorStudentRecordDTO mapToCoordinatorStudentRecordDTO(Internship i) {
        String reportStatus = "DRAFT";
        java.time.LocalDateTime submittedAt = null;

        if (i.getReports() != null && !i.getReports().isEmpty()) {
            // Find the first report with type INTERN
            for (Report report : i.getReports()) {
                if (report.getReportType() == ReportType.INTERN) {
                    reportStatus = report.getStatus() != null ? report.getStatus().name() : "DRAFT";
                    submittedAt = report.getSubmissionDate();
                    break;
                }
            }
        }

        return CoordinatorStudentRecordDTO.builder()
                .studentId(i.getStudent().getId())
                .internshipId(i.getId())
                .studentName(i.getStudent().getFirstName() + " " + i.getStudent().getLastName())
                .studentNumber(i.getStudent().getStudentNumber())
                .companyName(i.getSupervisor() != null && i.getSupervisor().getCompany() != null
                        ? i.getSupervisor().getCompany().getCompanyName() : "N/A")
                .course(i.getCourse() != null ? i.getCourse().getCourseCode() : "N/A")
                .status(i.getStatus() != null ? i.getStatus().name() : "PENDING")
                .reportStatus(reportStatus)
                .reportSubmittedAt(submittedAt)
                .build();
    }

    @Transactional
    public Internship updateInternshipStatus(UUID id, InternshipStatus newStatus) {
        Internship internship = getInternshipById(id);
        internship.setStatus(newStatus);
        Internship savedInternship = internshipRepository.save(internship);
        notificationService.notifyStudentInternshipStatusChange(savedInternship, newStatus);
        return savedInternship;
    }

    @Transactional
    public void deleteInternship(UUID id) {
        if (!internshipRepository.existsById(id)) {
            throw new IllegalArgumentException("Internship not found with ID: " + id);
        }
        internshipRepository.deleteById(id);
    }
}