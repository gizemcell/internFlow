package tr.edu.hacettepe.internflow.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tr.edu.hacettepe.internflow.entity.Feedback;
import tr.edu.hacettepe.internflow.entity.Internship;
import tr.edu.hacettepe.internflow.entity.Report;
import tr.edu.hacettepe.internflow.entity.enums.InternshipStatus;
import tr.edu.hacettepe.internflow.entity.enums.ReportStatus;
import tr.edu.hacettepe.internflow.entity.enums.ReportType;
import tr.edu.hacettepe.internflow.entity.enums.UserRole;
import tr.edu.hacettepe.internflow.repository.FeedbackRepository;
import tr.edu.hacettepe.internflow.repository.InternshipRepository;
import tr.edu.hacettepe.internflow.repository.ReportRepository;
import tr.edu.hacettepe.internflow.dto.FeedbackRequestDTO;
import tr.edu.hacettepe.internflow.entity.base.User;
import tr.edu.hacettepe.internflow.repository.UserRepository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@Service
public class FeedbackService {

    private final FeedbackRepository feedbackRepository;
    private final ReportRepository reportRepository;
    private final InternshipRepository internshipRepository;
    private final UserRepository userRepository;
    private final NotificationService notificationService;

    public FeedbackService(
            FeedbackRepository feedbackRepository,
            ReportRepository reportRepository,
            InternshipRepository internshipRepository,
            UserRepository userRepository,
            NotificationService notificationService) {
        this.feedbackRepository = feedbackRepository;
        this.reportRepository = reportRepository;
        this.internshipRepository = internshipRepository;
        this.userRepository = userRepository;
        this.notificationService = notificationService;
    }

    @Transactional
    public Feedback processReportReview(UUID reportId, FeedbackRequestDTO dto) {
        Report report = reportRepository.findById(reportId)
                .orElseThrow(() -> new IllegalArgumentException("Report not found"));

        ReportStatus nextStatus = null;

        User currentUser = userRepository.findById(UUID.fromString(dto.getReviewerId()))
                .orElseThrow(() -> new RuntimeException("Kullanıcı bulunamadı: " + dto.getReviewerId()));

        if (dto.getStatus() == ReportStatus.APPROVED) {
            nextStatus = calculateNextApprovedStatus(report, currentUser);
        } else {
            if (currentUser.getRole() == UserRole.COORDINATOR) {
                nextStatus = ReportStatus.COORDINATOR_REVISION_REQUESTED;
                if (report.getInternship() != null) {
                    Internship internship = report.getInternship();
                    internship.setStatus(InternshipStatus.ONGOING);
                    internshipRepository.save(internship);
                }
            } else if (currentUser.getRole() == UserRole.SUPERVISOR) {
                nextStatus = ReportStatus.SUPERVISOR_REVISION_REQUESTED;
            }
        }

        report.setStatus(nextStatus);
        reportRepository.save(report);

        Feedback feedback = Feedback.builder()
                .report(report)
                .content(dto.getMessage())
                .createdAt(LocalDateTime.now())
                .build();

        if (nextStatus == ReportStatus.APPROVED) {
            checkAndCompleteInternship(report.getInternship());
        }

        Feedback savedFeedback = feedbackRepository.save(feedback);
        handleReviewNotifications(report, currentUser, nextStatus, dto.getMessage());
        return savedFeedback;
    }

    private void handleReviewNotifications(Report report, User reviewer, ReportStatus newStatus, String message) {
        if (report.getReportType() != ReportType.INTERN) {
            return;
        }

        Internship internship = report.getInternship();
        if (internship == null) {
            return;
        }

        if (reviewer.getRole() == UserRole.SUPERVISOR) {
            if (newStatus == ReportStatus.SUPERVISOR_REVISION_REQUESTED) {
                notificationService.notifyStudentSupervisorRevision(report, message);
            } else if (newStatus == ReportStatus.SUPERVISOR_APPROVED) {
                notificationService.notifyStudentSupervisorApprovedInternReport(report);
                notificationService.maybeNotifyCoordinatorsDocumentsReady(internship);
            }
            return;
        }

        if (reviewer.getRole() == UserRole.COORDINATOR) {
            if (newStatus == ReportStatus.COORDINATOR_REVISION_REQUESTED) {
                notificationService.notifyStudentCoordinatorRevision(report);
            } else if (newStatus == ReportStatus.APPROVED) {
                notificationService.notifyStudentCoordinatorApproved(report);
            }
        }
    }


    private ReportStatus calculateNextApprovedStatus(Report report, User user) {
        if (user.getRole() == UserRole.COORDINATOR) {
            return ReportStatus.APPROVED;
        }

        if (user.getRole() == UserRole.SUPERVISOR) {
            if (report.getReportType() == ReportType.INTERN) {
                return ReportStatus.SUPERVISOR_APPROVED;
            }
        }

        return report.getStatus();
    }

    private void checkAndCompleteInternship(Internship internship) {
        boolean allApproved = internship.getReports().stream()
                .filter(r -> r.getReportType() == ReportType.INTERN || r.getReportType() == ReportType.EVALUATION)
                .allMatch(r -> r.getStatus() == ReportStatus.APPROVED);

        if (allApproved && internship.getReports().size() >= 2) {
            internship.setStatus(InternshipStatus.COMPLETED);
            internshipRepository.save(internship);
        }
    }

    public Feedback getFeedbackById(Long id) {
        return feedbackRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Feedback not found with ID: " + id));
    }

    public List<Feedback> getFeedbacksByReportId(Long reportId) {
        // Requires a custom method in FeedbackRepository: List<Feedback> findByReportId(UUID reportId);
        return feedbackRepository.findByReportId(reportId);
    }

    @Transactional
    public Feedback updateFeedback(Long id, String newContent) {
        Feedback feedback = getFeedbackById(id);

        feedback.setContent(newContent);

        return feedbackRepository.save(feedback);
    }

    @Transactional
    public void deleteFeedback(Long id) {
        if (!feedbackRepository.existsById(id)) {
            throw new IllegalArgumentException("Feedback not found with ID: " + id);
        }
        feedbackRepository.deleteById(id);
    }
}