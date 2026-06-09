package tr.edu.hacettepe.internflow.service;

import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tr.edu.hacettepe.internflow.dto.ReportResponseDTO;
import tr.edu.hacettepe.internflow.dto.ReportSectionDTO;
import tr.edu.hacettepe.internflow.dto.ReportSectionUpdateDTO;
import tr.edu.hacettepe.internflow.dto.SectionDTO;
import tr.edu.hacettepe.internflow.entity.Report;
import tr.edu.hacettepe.internflow.entity.Internship;
import tr.edu.hacettepe.internflow.entity.Section;
import tr.edu.hacettepe.internflow.entity.ReportSection;
import tr.edu.hacettepe.internflow.entity.enums.InternshipStatus;
import tr.edu.hacettepe.internflow.entity.enums.ReportStatus;
import tr.edu.hacettepe.internflow.entity.enums.ReportType;
import tr.edu.hacettepe.internflow.repository.InternshipRepository;
import tr.edu.hacettepe.internflow.repository.ReportRepository;
import tr.edu.hacettepe.internflow.repository.ReportSectionRepository;
import tr.edu.hacettepe.internflow.repository.SectionRepository;
import tr.edu.hacettepe.internflow.entity.enums.UserRole;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;
import java.util.*;

@Service
@RequiredArgsConstructor
public class ReportService {

    private final ReportRepository reportRepository;
    private final SectionRepository sectionRepository;
    private final ReportSectionRepository reportSectionRepository;
    private final InternshipRepository internshipRepository;
    private final NotificationService notificationService;
    private final CurrentUserResolver currentUserResolver;

    private Report initializeReport(UUID internshipId, ReportType type) {
        Internship internship = internshipRepository.findById(internshipId)
                .orElseThrow(() -> new EntityNotFoundException("Staj kaydı bulunamadı."));

        Report report = Report.builder()
                .internship(internship)
                .reportType(type)
                .status(ReportStatus.DRAFT)
                .reportSections(new ArrayList<>())
                .build();

        Report savedReport = reportRepository.save(report);

        List<Section> templates = sectionRepository.findByReportType(type);
        List<ReportSection> reportSections = new ArrayList<>();

        for (Section s : templates) {
            ReportSection rs = new ReportSection();
            rs.setReport(savedReport);
            rs.setSection(s);
            rs.setContent("");
            reportSections.add(rs);
        }

        reportSectionRepository.saveAll(reportSections);
        savedReport.setReportSections(reportSections);

        return savedReport;
    }
    @Transactional
    public ReportResponseDTO getReportByInternshipAndType(UUID internshipId, ReportType type) {
        Report report = reportRepository.findByInternshipIdAndReportType(internshipId, type)
                .orElseGet(() -> initializeReport(internshipId, type));

        ReportResponseDTO response = new ReportResponseDTO();
        response.setId(report.getId());
        response.setInternshipId(report.getInternship().getId());
        response.setStatus(report.getStatus().name());
        response.setReportType(report.getReportType());

        List<ReportSectionDTO> sectionDTOList = new ArrayList<>();

        for (ReportSection rs : report.getReportSections()) {
            SectionDTO sDto = new SectionDTO();
            sDto.setId(rs.getSection().getId());
            sDto.setTitle(rs.getSection().getTitle());
            sDto.setSectionNumber(rs.getSection().getSectionNumber());
            sDto.setQuestion(rs.getSection().getQuestion());
            sDto.setQuestionType(rs.getSection().getQuestionType());

            ReportSectionDTO rsDto = new ReportSectionDTO();
            rsDto.setId(rs.getId());
            rsDto.setContent(rs.getContent());
            rsDto.setScore(rs.getScore());
            rsDto.setSection(sDto);

            sectionDTOList.add(rsDto);
        }
        response.setReportSections(sectionDTOList);

        return response;
    }

    public Report getReportById(UUID reportId) {
        return reportRepository.findById(reportId)
                .orElseThrow(() -> new IllegalArgumentException("Report not found with ID: " + reportId));
    }

    @Transactional
    public Report updateReportStatus(UUID reportId, String newStatus) {
        Report report = getReportById(reportId);
        ReportStatus previousStatus = report.getStatus();
        ReportStatus targetStatus = ReportStatus.valueOf(newStatus);
        report.setStatus(targetStatus);
        if (targetStatus == ReportStatus.SUBMITTED) {
            report.setSubmissionDate(LocalDateTime.now());
        }
        Report savedReport = reportRepository.save(report);
        if (targetStatus == ReportStatus.SUBMITTED) {
            handleReportSubmitted(savedReport, previousStatus);
        }
        return savedReport;
    }

    @Transactional
    public void updateReportSection(UUID reportId, Long rsId, String content) {
        ReportSection rs = reportSectionRepository.findById(rsId)
                .orElseThrow(() -> new RuntimeException("Rapor bölümü bulunamadı!"));

        if (!rs.getReport().getId().equals(reportId)) {
            throw new RuntimeException("Hatalı rapor-bölüm eşleşmesi!");
        }

        ReportStatus status = rs.getReport().getStatus();
        if (status != ReportStatus.DRAFT && status != ReportStatus.SUPERVISOR_REVISION_REQUESTED && status != ReportStatus.COORDINATOR_REVISION_REQUESTED) {
            throw new RuntimeException("Bu rapor gönderildiği için üzerinde değişiklik yapılamaz!");
        }

        rs.setContent(content);
    }

    @Transactional
    public void submitReport(UUID reportId) {
        Report report = reportRepository.findById(reportId)
                .orElseThrow(() -> new RuntimeException("Rapor bulunamadı!"));

        ReportStatus previousStatus = report.getStatus();

        if (previousStatus == ReportStatus.COORDINATOR_REVISION_REQUESTED) {
            report.setStatus(ReportStatus.SUPERVISOR_APPROVED);
        } else {
            report.setStatus(ReportStatus.SUBMITTED);
        }

        report.setSubmissionDate(LocalDateTime.now());
        Report savedReport = reportRepository.save(report);

        if (savedReport.getReportType() == ReportType.EVALUATION && savedReport.getInternship() != null) {
            Internship internship = savedReport.getInternship();
            internship.setStatus(InternshipStatus.PENDING);
            internshipRepository.save(internship);
        } else if (savedReport.getReportType() == ReportType.INTERN &&
                previousStatus == ReportStatus.COORDINATOR_REVISION_REQUESTED &&
                savedReport.getInternship() != null) {
            Internship internship = savedReport.getInternship();
            internship.setStatus(InternshipStatus.PENDING);
            internshipRepository.save(internship);
        }

        handleReportSubmitted(savedReport, previousStatus);
    }

    private void handleReportSubmitted(Report report, ReportStatus previousStatus) {
        if (report.getInternship() == null) {
            return;
        }

        UserRole submitterRole = resolveCurrentUserRole();
        Internship internship = report.getInternship();

        if (report.getReportType() == ReportType.EVALUATION) {
            if (submitterRole == UserRole.SUPERVISOR) {
                notificationService.maybeNotifyCoordinatorsDocumentsReady(internship);
            }
            return;
        }

        if (report.getReportType() != ReportType.INTERN) {
            return;
        }

        if (submitterRole == UserRole.STUDENT || submitterRole == null) {
            if (previousStatus == ReportStatus.COORDINATOR_REVISION_REQUESTED) {
                notificationService.notifyCoordinatorsRevisionResubmitted(report);
            } else {
                boolean resubmission = previousStatus == ReportStatus.SUPERVISOR_REVISION_REQUESTED;
                notificationService.notifySupervisorReportSubmitted(report, resubmission);
            }
        }
    }

    private UserRole resolveCurrentUserRole() {
        return currentUserResolver.resolveCurrentUser()
                .map(user -> user.getRole())
                .orElse(null);
    }

    @Transactional
    public void deleteReport(UUID reportId) {
        if (!reportRepository.existsById(reportId)) {
            throw new IllegalArgumentException("Report not found with ID: " + reportId);
        }
        reportRepository.deleteById(reportId);
    }

    @Transactional
    public void updateSectionsBulk(UUID reportId, List<ReportSectionUpdateDTO> updates) {
        Report report = reportRepository.findById(reportId)
                .orElseThrow(() -> new EntityNotFoundException("Report not found"));

        for (ReportSectionUpdateDTO update : updates) {
            report.getReportSections().stream()
                    .filter(rs -> rs.getId().equals(update.getId()))
                    .findFirst()
                    .ifPresent(rs -> rs.setContent(update.getContent()));
        }

        reportRepository.save(report);
    }

    @Transactional
    public void approveReportByCoordinator(UUID reportId) {
        Report report = reportRepository.findById(reportId)
                .orElseThrow(() -> new IllegalArgumentException("Report not found with ID: " + reportId));
        report.setStatus(ReportStatus.APPROVED);
        reportRepository.save(report);
    }
}