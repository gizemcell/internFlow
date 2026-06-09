package tr.edu.hacettepe.internflow.service;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import tr.edu.hacettepe.internflow.dto.FeedbackRequestDTO;
import tr.edu.hacettepe.internflow.entity.Coordinator;
import tr.edu.hacettepe.internflow.entity.Internship;
import tr.edu.hacettepe.internflow.entity.Report;
import tr.edu.hacettepe.internflow.entity.Student;
import tr.edu.hacettepe.internflow.entity.Supervisor;
import tr.edu.hacettepe.internflow.entity.enums.ReportStatus;
import tr.edu.hacettepe.internflow.entity.enums.ReportType;
import tr.edu.hacettepe.internflow.entity.enums.UserRole;
import tr.edu.hacettepe.internflow.repository.FeedbackRepository;
import tr.edu.hacettepe.internflow.repository.InternshipRepository;
import tr.edu.hacettepe.internflow.repository.ReportRepository;
import tr.edu.hacettepe.internflow.repository.UserRepository;

import java.util.Optional;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class FeedbackServiceNotificationTest {

    @Mock
    private FeedbackRepository feedbackRepository;
    @Mock
    private ReportRepository reportRepository;
    @Mock
    private InternshipRepository internshipRepository;
    @Mock
    private UserRepository userRepository;
    @Mock
    private NotificationService notificationService;

    @InjectMocks
    private FeedbackService feedbackService;

    @Test
    void processReportReview_supervisorRevision_notifiesStudentOnly() {
        UUID reportId = UUID.randomUUID();
        UUID supervisorId = UUID.randomUUID();
        Report report = buildInternReport(ReportStatus.SUBMITTED);
        Supervisor supervisor = buildSupervisor(supervisorId);

        FeedbackRequestDTO request = revisionRequestBySupervisor(supervisorId);

        when(reportRepository.findById(reportId)).thenReturn(Optional.of(report));
        when(userRepository.findById(supervisorId)).thenReturn(Optional.of(supervisor));
        when(feedbackRepository.save(any())).thenAnswer(invocation -> invocation.getArgument(0));

        feedbackService.processReportReview(reportId, request);

        verify(notificationService).notifyStudentSupervisorRevision(report, "Please expand section 2.");
        verify(notificationService, never()).notifyStudentCoordinatorRevision(any());
        verify(notificationService, never()).maybeNotifyCoordinatorsDocumentsReady(any());
    }

    @Test
    void processReportReview_supervisorApproval_doesNotNotifyCoordinatorUntilDocumentsComplete() {
        UUID reportId = UUID.randomUUID();
        UUID supervisorId = UUID.randomUUID();
        Report report = buildInternReport(ReportStatus.SUBMITTED);
        Supervisor supervisor = buildSupervisor(supervisorId);

        FeedbackRequestDTO request = approvalRequest(supervisorId);

        when(reportRepository.findById(reportId)).thenReturn(Optional.of(report));
        when(userRepository.findById(supervisorId)).thenReturn(Optional.of(supervisor));
        when(feedbackRepository.save(any())).thenAnswer(invocation -> invocation.getArgument(0));

        feedbackService.processReportReview(reportId, request);

        verify(notificationService).notifyStudentSupervisorApprovedInternReport(report);
        verify(notificationService).maybeNotifyCoordinatorsDocumentsReady(report.getInternship());
        verify(notificationService, never()).notifyCoordinatorsDocumentsReady(any());
        verify(notificationService, never()).notifyCoordinatorsRevisionResubmitted(any());
    }

    @Test
    void processReportReview_coordinatorRevision_notifiesStudentOnly() {
        UUID reportId = UUID.randomUUID();
        UUID coordinatorUserId = UUID.randomUUID();
        Report report = buildInternReport(ReportStatus.SUPERVISOR_APPROVED);
        Coordinator coordinator = buildCoordinator(coordinatorUserId);

        FeedbackRequestDTO request = revisionRequestByCoordinator(coordinatorUserId);

        when(reportRepository.findById(reportId)).thenReturn(Optional.of(report));
        when(userRepository.findById(coordinatorUserId)).thenReturn(Optional.of(coordinator));
        when(feedbackRepository.save(any())).thenAnswer(invocation -> invocation.getArgument(0));

        feedbackService.processReportReview(reportId, request);

        verify(notificationService).notifyStudentCoordinatorRevision(report);
        verify(notificationService, never()).notifyStudentSupervisorRevision(any(), any());
        verify(notificationService, never()).maybeNotifyCoordinatorsDocumentsReady(any());
    }

    @Test
    void processReportReview_coordinatorApproval_notifiesStudent() {
        UUID reportId = UUID.randomUUID();
        UUID coordinatorUserId = UUID.randomUUID();
        Report report = buildInternReport(ReportStatus.SUPERVISOR_APPROVED);
        Coordinator coordinator = buildCoordinator(coordinatorUserId);

        FeedbackRequestDTO request = approvalRequest(coordinatorUserId);

        when(reportRepository.findById(reportId)).thenReturn(Optional.of(report));
        when(userRepository.findById(coordinatorUserId)).thenReturn(Optional.of(coordinator));
        when(feedbackRepository.save(any())).thenAnswer(invocation -> invocation.getArgument(0));

        feedbackService.processReportReview(reportId, request);

        verify(notificationService).notifyStudentCoordinatorApproved(report);
    }

    private FeedbackRequestDTO revisionRequestBySupervisor(UUID reviewerId) {
        FeedbackRequestDTO request = new FeedbackRequestDTO();
        request.setReviewerId(reviewerId.toString());
        request.setStatus(ReportStatus.SUPERVISOR_REVISION_REQUESTED);
        request.setMessage("Please expand section 2.");
        return request;
    }

    private FeedbackRequestDTO revisionRequestByCoordinator(UUID reviewerId) {
        FeedbackRequestDTO request = new FeedbackRequestDTO();
        request.setReviewerId(reviewerId.toString());
        request.setStatus(ReportStatus.COORDINATOR_REVISION_REQUESTED);
        request.setMessage("Please expand section 2.");
        return request;
    }

    private FeedbackRequestDTO approvalRequest(UUID reviewerId) {
        FeedbackRequestDTO request = new FeedbackRequestDTO();
        request.setReviewerId(reviewerId.toString());
        request.setStatus(ReportStatus.APPROVED);
        request.setMessage("Looks good.");
        return request;
    }

    private Report buildInternReport(ReportStatus status) {
        Student student = new Student();
        student.setId(UUID.randomUUID());

        Internship internship = new Internship();
        internship.setId(UUID.randomUUID());
        internship.setStudent(student);

        Report report = new Report();
        report.setId(UUID.randomUUID());
        report.setInternship(internship);
        report.setReportType(ReportType.INTERN);
        report.setStatus(status);
        return report;
    }

    private Supervisor buildSupervisor(UUID supervisorId) {
        Supervisor supervisor = new Supervisor();
        supervisor.setId(supervisorId);
        supervisor.setRole(UserRole.SUPERVISOR);
        return supervisor;
    }

    private Coordinator buildCoordinator(UUID coordinatorId) {
        Coordinator coordinator = new Coordinator();
        coordinator.setId(coordinatorId);
        coordinator.setRole(UserRole.COORDINATOR);
        return coordinator;
    }
}
