package tr.edu.hacettepe.internflow.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import tr.edu.hacettepe.internflow.dto.UnreadCountResponseDTO;
import tr.edu.hacettepe.internflow.entity.Coordinator;
import tr.edu.hacettepe.internflow.entity.Internship;
import tr.edu.hacettepe.internflow.entity.Notification;
import tr.edu.hacettepe.internflow.entity.Report;
import tr.edu.hacettepe.internflow.entity.Student;
import tr.edu.hacettepe.internflow.entity.enums.NotificationCategory;
import tr.edu.hacettepe.internflow.entity.enums.NotificationTargetType;
import tr.edu.hacettepe.internflow.entity.enums.ReportStatus;
import tr.edu.hacettepe.internflow.entity.enums.ReportType;
import tr.edu.hacettepe.internflow.entity.enums.UserRole;
import tr.edu.hacettepe.internflow.entity.Supervisor;
import tr.edu.hacettepe.internflow.repository.CoordinatorRepository;
import tr.edu.hacettepe.internflow.repository.NotificationReadReceiptRepository;
import tr.edu.hacettepe.internflow.repository.NotificationRepository;
import tr.edu.hacettepe.internflow.repository.ReportRepository;
import tr.edu.hacettepe.internflow.repository.UserRepository;

import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class NotificationServiceTest {

    @Mock
    private NotificationRepository notificationRepository;

    @Mock
    private NotificationReadReceiptRepository readReceiptRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private CoordinatorRepository coordinatorRepository;

    @Mock
    private ReportRepository reportRepository;

    @InjectMocks
    private NotificationService notificationService;

    private UUID studentId;
    private UUID coordinatorId;
    private UUID otherUserId;
    private Student student;
    private Coordinator coordinator;

    @BeforeEach
    void setUp() {
        studentId = UUID.randomUUID();
        coordinatorId = UUID.randomUUID();
        otherUserId = UUID.randomUUID();

        student = new Student();
        student.setId(studentId);
        student.setRole(UserRole.STUDENT);
        student.setFirstName("Ada");
        student.setLastName("Lovelace");

        coordinator = new Coordinator();
        coordinator.setId(coordinatorId);
        coordinator.setRole(UserRole.COORDINATOR);
        coordinator.setFirstName("Coord");
        coordinator.setLastName("One");
    }

    @Test
    void getNotifications_studentSeesOnlyOwnIndividualAndRoleBroadcasts() {
        Notification ownUnread = individualNotification(1L, studentId, false);
        Notification ownRead = individualNotification(2L, studentId, true);
        Notification global = broadcastNotification(3L, NotificationTargetType.GLOBAL, false);
        Notification allStudents = broadcastNotification(4L, NotificationTargetType.ALL_STUDENTS, false);
        Notification allCoordinators = broadcastNotification(5L, NotificationTargetType.ALL_COORDINATORS, false);
        Notification otherIndividual = individualNotification(6L, otherUserId, false);
        Notification coordinatorIndividual = individualNotification(7L, coordinatorId, false);

        when(userRepository.findById(studentId)).thenReturn(Optional.of(student));
        when(notificationRepository.findByUserIdAndTargetTypeOrderByCreatedAtDesc(
                studentId, NotificationTargetType.INDIVIDUAL))
                .thenReturn(List.of(ownUnread, ownRead));
        when(notificationRepository.findByTargetTypeInOrderByCreatedAtDesc(any()))
                .thenReturn(List.of(global, allStudents, allCoordinators, coordinatorIndividual));
        when(readReceiptRepository.findReadNotificationIds(eq(studentId), any())).thenReturn(Set.of());

        var result = notificationService.getNotifications(studentId);

        assertEquals(4, result.size());
        assertTrue(result.stream().anyMatch(dto -> dto.getId().equals(1L)));
        assertTrue(result.stream().anyMatch(dto -> dto.getId().equals(2L)));
        assertTrue(result.stream().anyMatch(dto -> dto.getId().equals(3L)));
        assertTrue(result.stream().anyMatch(dto -> dto.getId().equals(4L)));
        assertTrue(result.stream().noneMatch(dto -> dto.getId().equals(5L)));
        assertTrue(result.stream().noneMatch(dto -> dto.getId().equals(6L)));
        assertTrue(result.stream().noneMatch(dto -> dto.getId().equals(7L)));
    }

    @Test
    void getUnreadCount_studentCountsOnlyVisibleUnreadNotifications() {
        when(userRepository.findById(studentId)).thenReturn(Optional.of(student));
        when(notificationRepository.countByUserIdAndTargetTypeAndReadFalse(
                studentId, NotificationTargetType.INDIVIDUAL)).thenReturn(2L);
        when(notificationRepository.countUnreadBroadcastNotifications(eq(studentId), any())).thenReturn(2L);

        UnreadCountResponseDTO result = notificationService.getUnreadCount(studentId);

        assertEquals(4L, result.getUnreadCount());
        verify(notificationRepository).countByUserIdAndTargetTypeAndReadFalse(
                studentId, NotificationTargetType.INDIVIDUAL);
    }

    @Test
    void markAsRead_rejectsNotificationForAnotherUser() {
        Notification otherUsersNotification = individualNotification(9L, otherUserId, false);

        when(userRepository.findById(studentId)).thenReturn(Optional.of(student));
        when(notificationRepository.findById(9L)).thenReturn(Optional.of(otherUsersNotification));

        assertThrows(IllegalArgumentException.class, () -> notificationService.markAsRead(9L, studentId));
        verify(notificationRepository, never()).save(any());
    }

    @Test
    void markAsRead_marksIndividualNotificationAsRead() {
        Notification notification = individualNotification(3L, studentId, false);

        when(userRepository.findById(studentId)).thenReturn(Optional.of(student));
        when(notificationRepository.findById(3L)).thenReturn(Optional.of(notification));

        var response = notificationService.markAsRead(3L, studentId);

        assertTrue(response.isRead());
        assertTrue(notification.isRead());
        verify(notificationRepository).save(notification);
    }

    @Test
    void notifyCoordinatorsDocumentsReady_createsNotificationForEachCoordinator() {
        Coordinator secondCoordinator = new Coordinator();
        secondCoordinator.setId(UUID.randomUUID());
        secondCoordinator.setRole(UserRole.COORDINATOR);

        Internship internship = buildInternship();

        when(coordinatorRepository.findAll()).thenReturn(List.of(coordinator, secondCoordinator));
        when(notificationRepository.saveAndFlush(any())).thenAnswer(invocation -> {
            Notification saved = invocation.getArgument(0);
            saved.setId(10L);
            return saved;
        });
        when(userRepository.findById(coordinatorId)).thenReturn(Optional.of(coordinator));
        when(userRepository.findById(secondCoordinator.getId())).thenReturn(Optional.of(secondCoordinator));

        notificationService.notifyCoordinatorsDocumentsReady(internship);

        ArgumentCaptor<Notification> captor = ArgumentCaptor.forClass(Notification.class);
        verify(notificationRepository, org.mockito.Mockito.times(2)).saveAndFlush(captor.capture());
        assertEquals(NotificationTargetType.INDIVIDUAL, captor.getValue().getTargetType());
    }

    @Test
    void maybeNotifyCoordinatorsDocumentsReady_skipsWhenEvaluationNotSubmitted() {
        Internship internship = buildInternship();
        Report internReport = buildInternReport(internship, ReportStatus.SUPERVISOR_APPROVED);

        when(reportRepository.findByInternshipIdAndReportType(internship.getId(), ReportType.INTERN))
                .thenReturn(Optional.of(internReport));
        when(reportRepository.findByInternshipIdAndReportType(internship.getId(), ReportType.EVALUATION))
                .thenReturn(Optional.empty());

        notificationService.maybeNotifyCoordinatorsDocumentsReady(internship);

        verify(notificationRepository, never()).saveAndFlush(any());
    }

    @Test
    void maybeNotifyCoordinatorsDocumentsReady_notifiesWhenInternApprovedAndEvaluationSubmitted() {
        Internship internship = buildInternship();
        Report internReport = buildInternReport(internship, ReportStatus.SUPERVISOR_APPROVED);
        Report evaluationReport = new Report();
        evaluationReport.setReportType(ReportType.EVALUATION);
        evaluationReport.setStatus(ReportStatus.SUBMITTED);

        when(reportRepository.findByInternshipIdAndReportType(internship.getId(), ReportType.INTERN))
                .thenReturn(Optional.of(internReport));
        when(reportRepository.findByInternshipIdAndReportType(internship.getId(), ReportType.EVALUATION))
                .thenReturn(Optional.of(evaluationReport));
        when(coordinatorRepository.findAll()).thenReturn(List.of(coordinator));
        when(notificationRepository.saveAndFlush(any())).thenAnswer(invocation -> {
            Notification saved = invocation.getArgument(0);
            saved.setId(30L);
            return saved;
        });
        when(userRepository.findById(coordinatorId)).thenReturn(Optional.of(coordinator));

        notificationService.maybeNotifyCoordinatorsDocumentsReady(internship);

        verify(notificationRepository).saveAndFlush(any());
    }

    @Test
    void notifySupervisorReportSubmitted_notifiesAssignedSupervisor() {
        Internship internship = buildInternship();
        Report report = buildInternReport(internship, ReportStatus.SUBMITTED);

        when(notificationRepository.saveAndFlush(any())).thenAnswer(invocation -> {
            Notification saved = invocation.getArgument(0);
            saved.setId(20L);
            return saved;
        });
        when(userRepository.findById(internship.getSupervisor().getId())).thenReturn(Optional.of(internship.getSupervisor()));

        notificationService.notifySupervisorReportSubmitted(report, false);

        ArgumentCaptor<Notification> captor = ArgumentCaptor.forClass(Notification.class);
        verify(notificationRepository).saveAndFlush(captor.capture());
        assertEquals(internship.getSupervisor().getId(), captor.getValue().getUserId());
        assertEquals("Student report submitted", captor.getValue().getTitle());
    }

    private Notification individualNotification(Long id, UUID userId, boolean read) {
        Notification notification = new Notification();
        notification.setId(id);
        notification.setUserId(userId);
        notification.setTitle("Title");
        notification.setContent("Content");
        notification.setCategory(NotificationCategory.INFO);
        notification.setTargetType(NotificationTargetType.INDIVIDUAL);
        notification.setRead(read);
        return notification;
    }

    private Notification broadcastNotification(Long id, NotificationTargetType targetType, boolean read) {
        Notification notification = new Notification();
        notification.setId(id);
        notification.setTitle("Broadcast");
        notification.setContent("Broadcast content");
        notification.setCategory(NotificationCategory.INFO);
        notification.setTargetType(targetType);
        notification.setRead(read);
        return notification;
    }

    private Internship buildInternship() {
        Supervisor supervisor = new Supervisor();
        supervisor.setId(UUID.randomUUID());
        supervisor.setRole(UserRole.SUPERVISOR);

        Internship internship = new Internship();
        internship.setId(UUID.randomUUID());
        internship.setStudent(student);
        internship.setSupervisor(supervisor);
        return internship;
    }

    private Report buildInternReport(Internship internship, ReportStatus status) {
        Report report = new Report();
        report.setId(UUID.randomUUID());
        report.setInternship(internship);
        report.setReportType(ReportType.INTERN);
        report.setStatus(status);
        return report;
    }
}
