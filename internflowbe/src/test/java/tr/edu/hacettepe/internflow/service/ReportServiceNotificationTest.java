package tr.edu.hacettepe.internflow.service;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import tr.edu.hacettepe.internflow.entity.Internship;
import tr.edu.hacettepe.internflow.entity.Report;
import tr.edu.hacettepe.internflow.entity.Student;
import tr.edu.hacettepe.internflow.entity.Supervisor;
import tr.edu.hacettepe.internflow.entity.enums.ReportStatus;
import tr.edu.hacettepe.internflow.entity.enums.ReportType;
import tr.edu.hacettepe.internflow.entity.enums.UserRole;
import tr.edu.hacettepe.internflow.repository.InternshipRepository;
import tr.edu.hacettepe.internflow.repository.ReportRepository;
import tr.edu.hacettepe.internflow.repository.ReportSectionRepository;
import tr.edu.hacettepe.internflow.repository.SectionRepository;

import java.util.Optional;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ReportServiceNotificationTest {

    @Mock
    private ReportRepository reportRepository;
    @Mock
    private SectionRepository sectionRepository;
    @Mock
    private ReportSectionRepository reportSectionRepository;
    @Mock
    private InternshipRepository internshipRepository;
    @Mock
    private NotificationService notificationService;
    @Mock
    private CurrentUserResolver currentUserResolver;

    @InjectMocks
    private ReportService reportService;

    @Test
    void submitReport_studentFirstSubmit_notifiesSupervisorOnly() {
        UUID reportId = UUID.randomUUID();
        Report report = buildInternReport(ReportStatus.DRAFT);

        Student studentUser = new Student();
        studentUser.setRole(UserRole.STUDENT);

        when(reportRepository.findById(reportId)).thenReturn(Optional.of(report));
        when(reportRepository.save(any())).thenAnswer(invocation -> invocation.getArgument(0));
        when(currentUserResolver.resolveCurrentUser()).thenReturn(Optional.of(studentUser));

        reportService.submitReport(reportId);

        verify(notificationService).notifySupervisorReportSubmitted(eq(report), eq(false));
        verify(notificationService, never()).notifyCoordinatorsDocumentsReady(any());
        verify(notificationService, never()).notifyCoordinatorsRevisionResubmitted(any());
    }

    @Test
    void submitReport_studentResubmitAfterCoordinatorRevision_notifiesCoordinators() {
        UUID reportId = UUID.randomUUID();
        Report report = buildInternReport(ReportStatus.COORDINATOR_REVISION_REQUESTED);

        Student studentUser = new Student();
        studentUser.setRole(UserRole.STUDENT);

        when(reportRepository.findById(reportId)).thenReturn(Optional.of(report));
        when(reportRepository.save(any())).thenAnswer(invocation -> invocation.getArgument(0));
        when(currentUserResolver.resolveCurrentUser()).thenReturn(Optional.of(studentUser));
        when(notificationService.isCoordinatorReviewPhase(report.getInternship())).thenReturn(true);

        reportService.submitReport(reportId);

        verify(notificationService).notifyCoordinatorsRevisionResubmitted(report);
        verify(notificationService, never()).notifySupervisorReportSubmitted(any(), eq(false));
    }

    @Test
    void submitReport_studentResubmitAfterSupervisorRevision_notifiesSupervisor() {
        UUID reportId = UUID.randomUUID();
        Report report = buildInternReport(ReportStatus.SUPERVISOR_REVISION_REQUESTED);

        Student studentUser = new Student();
        studentUser.setRole(UserRole.STUDENT);

        when(reportRepository.findById(reportId)).thenReturn(Optional.of(report));
        when(reportRepository.save(any())).thenAnswer(invocation -> invocation.getArgument(0));
        when(currentUserResolver.resolveCurrentUser()).thenReturn(Optional.of(studentUser));
        when(notificationService.isCoordinatorReviewPhase(report.getInternship())).thenReturn(false);

        reportService.submitReport(reportId);

        verify(notificationService).notifySupervisorReportSubmitted(report, true);
        verify(notificationService, never()).notifyCoordinatorsRevisionResubmitted(any());
    }

    @Test
    void submitReport_supervisorEvaluationSubmit_mayNotifyCoordinatorsWhenDocumentsComplete() {
        UUID reportId = UUID.randomUUID();
        Report report = buildEvaluationReport(ReportStatus.DRAFT);

        Supervisor supervisorUser = new Supervisor();
        supervisorUser.setRole(UserRole.SUPERVISOR);

        when(reportRepository.findById(reportId)).thenReturn(Optional.of(report));
        when(reportRepository.save(any())).thenAnswer(invocation -> invocation.getArgument(0));
        when(currentUserResolver.resolveCurrentUser()).thenReturn(Optional.of(supervisorUser));

        reportService.submitReport(reportId);

        verify(notificationService).maybeNotifyCoordinatorsDocumentsReady(report.getInternship());
        verify(notificationService, never()).notifySupervisorReportSubmitted(any(), eq(false));
    }

    private Report buildInternReport(ReportStatus status) {
        Student student = new Student();
        student.setId(UUID.randomUUID());

        Supervisor supervisor = new Supervisor();
        supervisor.setId(UUID.randomUUID());

        Internship internship = new Internship();
        internship.setId(UUID.randomUUID());
        internship.setStudent(student);
        internship.setSupervisor(supervisor);

        Report report = new Report();
        report.setId(UUID.randomUUID());
        report.setInternship(internship);
        report.setReportType(ReportType.INTERN);
        report.setStatus(status);
        return report;
    }

    private Report buildEvaluationReport(ReportStatus status) {
        Report report = buildInternReport(status);
        report.setReportType(ReportType.EVALUATION);
        return report;
    }
}
