package tr.edu.hacettepe.internflow.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tr.edu.hacettepe.internflow.dto.CoordinatorStatisticsDTO;
import tr.edu.hacettepe.internflow.entity.*;
import tr.edu.hacettepe.internflow.entity.enums.ReportStatus;
import tr.edu.hacettepe.internflow.entity.enums.ReportType;
import tr.edu.hacettepe.internflow.repository.EnrollmentRepository;
import tr.edu.hacettepe.internflow.repository.InternshipRepository;
import tr.edu.hacettepe.internflow.repository.SemesterRepository;

import java.util.*;
import java.util.stream.Collectors;

@Service
public class CoordinatorStatisticsService {

    private final SemesterRepository semesterRepository;
    private final InternshipRepository internshipRepository;
    private final EnrollmentRepository enrollmentRepository;

    public CoordinatorStatisticsService(
            SemesterRepository semesterRepository,
            InternshipRepository internshipRepository,
            EnrollmentRepository enrollmentRepository) {
        this.semesterRepository = semesterRepository;
        this.internshipRepository = internshipRepository;
        this.enrollmentRepository = enrollmentRepository;
    }

    @Transactional(readOnly = true)
    public CoordinatorStatisticsDTO getStatistics() {
        // Find the active semester
        List<Semester> activeSemesters = semesterRepository.findByIsActiveTrue();
        if (activeSemesters.isEmpty()) {
            return emptyStatistics(null);
        }

        Semester activeSemester = activeSemesters.get(0);
        UUID semesterId = activeSemester.getId();

        // Total enrollments in active semester
        long totalEnrollments = enrollmentRepository.countBySemesterId(semesterId);

        // Fetch all internships for the active semester
        List<Internship> internships = internshipRepository.findBySemesterId(semesterId);
        long totalInternships = internships.size();

        long missingInternships = Math.max(0, totalEnrollments - totalInternships);

        // Calculate distributions
        Map<String, Long> internshipStatusDistribution = new HashMap<>();
        Map<String, Long> reportStatusDistribution = new HashMap<>();
        Map<String, Long> courseDistribution = new HashMap<>();
        Map<String, Long> fieldDistribution = new HashMap<>();
        Map<String, Long> companyDistribution = new HashMap<>();

        long reportsWaitingReview = 0;

        for (Internship internship : internships) {
            // Internship Status
            String status = internship.getStatus() != null ? internship.getStatus().name() : "UNKNOWN";
            internshipStatusDistribution.merge(status, 1L, Long::sum);

            // Course
            String courseCode = internship.getCourse() != null ? internship.getCourse().getCourseCode() : "UNKNOWN";
            courseDistribution.merge(courseCode, 1L, Long::sum);

            // Field — null-safe; unknown legacy values map to OTHER at enum level so this is always safe
            String field = internship.getField() != null ? internship.getField().name() : "OTHER";
            fieldDistribution.merge(field, 1L, Long::sum);

            // Top Companies
            if (internship.getSupervisor() != null && internship.getSupervisor().getCompany() != null) {
                String companyName = internship.getSupervisor().getCompany().getCompanyName();
                companyDistribution.merge(companyName, 1L, Long::sum);
            }

            // Reports — only count INTERN-type reports
            if (internship.getReports() != null) {
                for (Report report : internship.getReports()) {
                    if (report.getReportType() == ReportType.INTERN) {
                        String repStatus = report.getStatus() != null ? report.getStatus().name() : "DRAFT";
                        reportStatusDistribution.merge(repStatus, 1L, Long::sum);

                        if (report.getStatus() == ReportStatus.SUPERVISOR_APPROVED
                                || report.getStatus() == ReportStatus.SUBMITTED) {
                            reportsWaitingReview++;
                        }
                    }
                }
            }
        }

        // Sort Top Companies descending, take top 5
        List<CoordinatorStatisticsDTO.CompanyStatsDTO> topCompanies = companyDistribution.entrySet().stream()
                .map(e -> new CoordinatorStatisticsDTO.CompanyStatsDTO(e.getKey(), e.getValue()))
                .sorted(Comparator.comparingLong(CoordinatorStatisticsDTO.CompanyStatsDTO::getCount).reversed())
                .limit(5)
                .collect(Collectors.toList());

        return CoordinatorStatisticsDTO.builder()
                .semesterId(semesterId)
                .kpis(CoordinatorStatisticsDTO.KpiDTO.builder()
                        .totalEnrollments(totalEnrollments)
                        .totalInternships(totalInternships)
                        .missingInternships(missingInternships)
                        .reportsWaitingReview(reportsWaitingReview)
                        .build())
                .internshipStatusDistribution(internshipStatusDistribution)
                .reportStatusDistribution(reportStatusDistribution)
                .courseDistribution(courseDistribution)
                .fieldDistribution(fieldDistribution)
                .topCompanies(topCompanies)
                .build();
    }

    private CoordinatorStatisticsDTO emptyStatistics(UUID semesterId) {
        return CoordinatorStatisticsDTO.builder()
                .semesterId(semesterId)
                .kpis(new CoordinatorStatisticsDTO.KpiDTO(0, 0, 0, 0))
                .internshipStatusDistribution(Collections.emptyMap())
                .reportStatusDistribution(Collections.emptyMap())
                .courseDistribution(Collections.emptyMap())
                .fieldDistribution(Collections.emptyMap())
                .topCompanies(Collections.emptyList())
                .build();
    }
}
