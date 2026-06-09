package tr.edu.hacettepe.internflow.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;
import tr.edu.hacettepe.internflow.dto.MarkAllReadResponseDTO;
import tr.edu.hacettepe.internflow.dto.MarkReadResponseDTO;
import tr.edu.hacettepe.internflow.dto.NotificationResponseDTO;
import tr.edu.hacettepe.internflow.dto.UnreadCountResponseDTO;
import tr.edu.hacettepe.internflow.entity.Coordinator;
import tr.edu.hacettepe.internflow.entity.Internship;
import tr.edu.hacettepe.internflow.entity.Notification;
import tr.edu.hacettepe.internflow.entity.NotificationReadReceipt;
import tr.edu.hacettepe.internflow.entity.Report;
import tr.edu.hacettepe.internflow.entity.Semester;
import tr.edu.hacettepe.internflow.entity.Student;
import tr.edu.hacettepe.internflow.entity.base.User;
import tr.edu.hacettepe.internflow.entity.enums.InternshipStatus;
import tr.edu.hacettepe.internflow.entity.enums.NotificationCategory;
import tr.edu.hacettepe.internflow.entity.enums.NotificationTargetType;
import tr.edu.hacettepe.internflow.entity.enums.ReportStatus;
import tr.edu.hacettepe.internflow.entity.enums.ReportType;
import tr.edu.hacettepe.internflow.entity.enums.UserRole;
import tr.edu.hacettepe.internflow.repository.CoordinatorRepository;
import tr.edu.hacettepe.internflow.repository.NotificationReadReceiptRepository;
import tr.edu.hacettepe.internflow.repository.NotificationRepository;
import tr.edu.hacettepe.internflow.repository.ReportRepository;
import tr.edu.hacettepe.internflow.repository.UserRepository;

import java.util.Optional;

import java.io.IOException;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;

@Service
public class NotificationService {

    private static final long SSE_TIMEOUT_MS = 30L * 60L * 1000L;

    private final NotificationRepository notificationRepository;
    private final NotificationReadReceiptRepository readReceiptRepository;
    private final UserRepository userRepository;
    private final CoordinatorRepository coordinatorRepository;
    private final ReportRepository reportRepository;
    private final Map<UUID, CopyOnWriteArrayList<SseEmitter>> emitters = new ConcurrentHashMap<>();
    private final Map<UUID, UserRole> onlineUserRoles = new ConcurrentHashMap<>();

    public NotificationService(
            NotificationRepository notificationRepository,
            NotificationReadReceiptRepository readReceiptRepository,
            UserRepository userRepository,
            CoordinatorRepository coordinatorRepository,
            ReportRepository reportRepository) {
        this.notificationRepository = notificationRepository;
        this.readReceiptRepository = readReceiptRepository;
        this.userRepository = userRepository;
        this.coordinatorRepository = coordinatorRepository;
        this.reportRepository = reportRepository;
    }

    @Transactional
    public NotificationResponseDTO sendIndividual(
            UUID userId,
            String title,
            String content,
            NotificationCategory category,
            String actionUrl) {
        validateExistingUser(userId);
        validateNotificationContent(title, content, category);

        Notification notification = new Notification();
        notification.setUserId(userId);
        notification.setTitle(title.trim());
        notification.setContent(content.trim());
        notification.setActionUrl(normalizeActionUrl(actionUrl));
        notification.setCategory(category);
        notification.setTargetType(NotificationTargetType.INDIVIDUAL);
        notification.setRead(false);

        Notification savedNotification = notificationRepository.saveAndFlush(notification);
        NotificationResponseDTO response = toResponseDTO(savedNotification, false);
        pushToUser(userId, response);
        return response;
    }

    @Transactional
    public NotificationResponseDTO sendBroadcast(
            String title,
            String content,
            NotificationCategory category,
            NotificationTargetType targetType,
            String actionUrl) {
        validateNotificationContent(title, content, category);
        validateBroadcastTargetType(targetType);

        Notification notification = new Notification();
        notification.setTitle(title.trim());
        notification.setContent(content.trim());
        notification.setActionUrl(normalizeActionUrl(actionUrl));
        notification.setCategory(category);
        notification.setTargetType(targetType);
        notification.setRead(false);

        Notification savedNotification = notificationRepository.saveAndFlush(notification);
        pushBroadcast(savedNotification);
        return toResponseDTO(savedNotification, false);
    }

    @Transactional(readOnly = true)
    public List<NotificationResponseDTO> getNotifications(UUID currentUserId) {
        User currentUser = getUser(currentUserId);
        Set<NotificationTargetType> visibleBroadcastTypes = getVisibleBroadcastTypes(currentUser.getRole());

        List<Notification> notifications = collectVisibleNotifications(currentUser, visibleBroadcastTypes);

        Set<Long> readBroadcastIds = getReadBroadcastIds(currentUser.getId(), notifications);

        return notifications.stream()
                .sorted(Comparator.comparing(Notification::getCreatedAt, Comparator.nullsLast(Comparator.naturalOrder())).reversed())
                .map(notification -> toResponseDTO(notification, isReadForUser(notification, currentUser.getId(), readBroadcastIds)))
                .toList();
    }

    @Transactional
    public MarkReadResponseDTO markAsRead(Long notificationId, UUID currentUserId) {
        User currentUser = getUser(currentUserId);
        Notification notification = notificationRepository.findById(notificationId)
                .orElseThrow(() -> new IllegalArgumentException("Notification not found with ID: " + notificationId));

        if (!isVisibleToUser(notification, currentUser)) {
            throw new IllegalArgumentException("Notification is not visible to the current user.");
        }

        if (notification.getTargetType() == NotificationTargetType.INDIVIDUAL) {
            notification.setRead(true);
            notificationRepository.save(notification);
        } else if (!readReceiptRepository.existsByUserIdAndNotificationId(currentUser.getId(), notification.getId())) {
            NotificationReadReceipt receipt = new NotificationReadReceipt();
            receipt.setUserId(currentUser.getId());
            receipt.setNotification(notification);
            receipt.setReadAt(LocalDateTime.now());
            readReceiptRepository.save(receipt);
        }

        return new MarkReadResponseDTO(notification.getId(), true);
    }

    @Transactional
    public MarkAllReadResponseDTO markAllAsRead(UUID currentUserId) {
        User currentUser = getUser(currentUserId);
        Set<NotificationTargetType> visibleBroadcastTypes = getVisibleBroadcastTypes(currentUser.getRole());
        int markedCount = 0;

        List<Notification> unreadIndividual = notificationRepository.findByUserIdAndTargetTypeAndReadFalse(
                currentUser.getId(),
                NotificationTargetType.INDIVIDUAL
        );
        for (Notification notification : unreadIndividual) {
            notification.setRead(true);
            markedCount++;
        }
        if (!unreadIndividual.isEmpty()) {
            notificationRepository.saveAll(unreadIndividual);
        }

        List<Notification> broadcasts = notificationRepository.findByTargetTypeInOrderByCreatedAtDesc(visibleBroadcastTypes)
                .stream()
                .filter(notification -> isVisibleToUser(notification, currentUser))
                .toList();
        Set<Long> readBroadcastIds = getReadBroadcastIds(currentUser.getId(), broadcasts);
        for (Notification notification : broadcasts) {
            if (!readBroadcastIds.contains(notification.getId())
                    && !readReceiptRepository.existsByUserIdAndNotificationId(currentUser.getId(), notification.getId())) {
                NotificationReadReceipt receipt = new NotificationReadReceipt();
                receipt.setUserId(currentUser.getId());
                receipt.setNotification(notification);
                receipt.setReadAt(LocalDateTime.now());
                readReceiptRepository.save(receipt);
                markedCount++;
            }
        }

        return new MarkAllReadResponseDTO(markedCount);
    }

    @Transactional(readOnly = true)
    public UnreadCountResponseDTO getUnreadCount(UUID currentUserId) {
        User currentUser = getUser(currentUserId);
        Set<NotificationTargetType> visibleBroadcastTypes = getVisibleBroadcastTypes(currentUser.getRole());

        long individualUnreadCount = notificationRepository.countByUserIdAndTargetTypeAndReadFalse(
                currentUser.getId(),
                NotificationTargetType.INDIVIDUAL
        );
        long broadcastUnreadCount = notificationRepository.countUnreadBroadcastNotifications(
                currentUser.getId(),
                visibleBroadcastTypes
        );

        return new UnreadCountResponseDTO(individualUnreadCount + broadcastUnreadCount);
    }

    @Transactional(readOnly = true)
    public SseEmitter subscribe(UUID currentUserId) {
        User currentUser = getUser(currentUserId);
        SseEmitter emitter = new SseEmitter(SSE_TIMEOUT_MS);

        emitters.computeIfAbsent(currentUser.getId(), key -> new CopyOnWriteArrayList<>()).add(emitter);
        onlineUserRoles.put(currentUser.getId(), currentUser.getRole());

        emitter.onCompletion(() -> removeEmitter(currentUser.getId(), emitter));
        emitter.onTimeout(() -> removeEmitter(currentUser.getId(), emitter));
        emitter.onError(error -> removeEmitter(currentUser.getId(), emitter));

        try {
            emitter.send(SseEmitter.event()
                    .name("connected")
                    .data(Map.of("userId", currentUser.getId().toString())));
        } catch (IOException | IllegalStateException e) {
            removeEmitter(currentUser.getId(), emitter);
            emitter.completeWithError(e);
        }

        return emitter;
    }

    public void validateNotificationSender(UUID authorId) {
        User author = getUser(authorId);

        if (author.getRole() != UserRole.ADMIN && author.getRole() != UserRole.COORDINATOR) {
            throw new IllegalArgumentException("Only admins and coordinators can create notifications from the API.");
        }
    }

    public void notifySupervisorReportSubmitted(Report report, boolean resubmission) {
        Internship internship = requireInternshipWithSupervisorAndStudent(report);
        if (internship == null || report.getReportType() != ReportType.INTERN) {
            return;
        }

        String studentName = formatStudentName(internship.getStudent());
        String content = resubmission
                ? studentName + " resubmitted their internship report. Supervisor review is required."
                : studentName + " submitted their internship report. Supervisor review is required.";

        sendIndividual(
                internship.getSupervisor().getId(),
                "Student report submitted",
                content,
                NotificationCategory.INFO,
                "/supervisor/report/" + internship.getId()
        );
    }

    public void notifyCoordinatorsDocumentsReady(Internship internship) {
        if (internship == null || internship.getStudent() == null) {
            return;
        }

        String studentName = formatStudentName(internship.getStudent());
        String actionUrl = "/coordinator/report-review/" + internship.getId();

        notifyAllCoordinators(
                "Internship documents ready for review",
                studentName + "'s internship documents are ready for coordinator review.",
                NotificationCategory.INFO,
                actionUrl
        );
    }

    public void maybeNotifyCoordinatorsDocumentsReady(Internship internship) {
        if (internship == null || internship.getStudent() == null) {
            return;
        }
        if (areSupervisorDocumentsComplete(internship)) {
            notifyCoordinatorsDocumentsReady(internship);
        }
    }

    public void notifyCoordinatorsRevisionResubmitted(Report report) {
        Internship internship = requireInternshipWithStudent(report);
        if (internship == null || report.getReportType() != ReportType.INTERN) {
            return;
        }

        String studentName = formatStudentName(internship.getStudent());
        notifyAllCoordinators(
                "Internship documents resubmitted",
                studentName + " completed the requested revisions. Internship documents are ready for coordinator review.",
                NotificationCategory.INFO,
                "/coordinator/report-review/" + internship.getId()
        );
    }

    public void notifyStudentCoordinatorRevision(Report report) {
        Internship internship = requireInternshipWithStudent(report);
        if (internship == null) {
            return;
        }

        sendIndividual(
                internship.getStudent().getId(),
                "Revision requested",
                "Coordinator requested revision for your internship documents.",
                NotificationCategory.WARNING,
                "/student/report/" + internship.getId()
        );
    }

    public void notifyStudentSupervisorRevision(Report report, String feedbackMessage) {
        Internship internship = requireInternshipWithStudent(report);
        if (internship == null || report.getReportType() != ReportType.INTERN) {
            return;
        }

        String content = "Your supervisor requested revision for your internship report.";
        if (feedbackMessage != null && !feedbackMessage.isBlank()) {
            content += " Feedback: " + feedbackMessage.trim();
        }

        sendIndividual(
                internship.getStudent().getId(),
                "Supervisor revision requested",
                content,
                NotificationCategory.WARNING,
                "/student/report/" + internship.getId()
        );
    }

    public void notifyStudentSupervisorApprovedInternReport(Report report) {
        Internship internship = requireInternshipWithStudent(report);
        if (internship == null || report.getReportType() != ReportType.INTERN) {
            return;
        }

        sendIndividual(
                internship.getStudent().getId(),
                "Supervisor approved your internship report",
                "Your supervisor has approved your internship report.",
                NotificationCategory.SUCCESS,
                "/student/report/" + internship.getId()
        );
    }

    public void notifyStudentCoordinatorApproved(Report report) {
        Internship internship = requireInternshipWithStudent(report);
        if (internship == null) {
            return;
        }

        Student student = internship.getStudent();
        String studentName = formatStudentName(student);

        sendIndividual(
                student.getId(),
                "Internship documents approved",
                "Your internship documents have been approved by the coordinator.",
                NotificationCategory.SUCCESS,
                "/student/report/" + internship.getId()
        );

        if (internship.getStatus() == InternshipStatus.COMPLETED) {
            sendIndividual(
                    student.getId(),
                    "Internship completed",
                    "Congratulations " + studentName + "! All required reports are approved and your internship is marked completed.",
                    NotificationCategory.SUCCESS,
                    "/student"
            );
        }
    }

    public boolean isCoordinatorReviewPhase(Internship internship) {
        if (internship == null || internship.getId() == null) {
            return false;
        }

        return findReport(internship.getId(), ReportType.EVALUATION)
                .map(report -> report.getStatus() == ReportStatus.SUBMITTED
                        || report.getStatus() == ReportStatus.APPROVED)
                .orElse(false);
    }

    public boolean areSupervisorDocumentsComplete(Internship internship) {
        if (internship == null || internship.getId() == null) {
            return false;
        }

        boolean internApproved = findReport(internship.getId(), ReportType.INTERN)
                .map(report -> report.getStatus() == ReportStatus.SUPERVISOR_APPROVED)
                .orElse(false);

        boolean evaluationSubmitted = findReport(internship.getId(), ReportType.EVALUATION)
                .map(report -> report.getStatus() == ReportStatus.SUBMITTED)
                .orElse(false);

        return internApproved && evaluationSubmitted;
    }

    private Optional<Report> findReport(UUID internshipId, ReportType reportType) {
        return reportRepository.findByInternshipIdAndReportType(internshipId, reportType);
    }

    private Internship requireInternshipWithSupervisorAndStudent(Report report) {
        if (report == null || report.getInternship() == null) {
            return null;
        }
        Internship internship = report.getInternship();
        if (internship.getStudent() == null || internship.getSupervisor() == null) {
            return null;
        }
        return internship;
    }

    private Internship requireInternshipWithStudent(Report report) {
        if (report == null || report.getInternship() == null || report.getInternship().getStudent() == null) {
            return null;
        }
        return report.getInternship();
    }

    private String formatStudentName(Student student) {
        return student.getFirstName() + " " + student.getLastName();
    }

    public void notifyStudentInternshipStatusChange(Internship internship, InternshipStatus newStatus) {
        if (internship == null || internship.getStudent() == null || newStatus == null) {
            return;
        }

        String title;
        String content;
        NotificationCategory category;

        switch (newStatus) {
            case PENDING -> {
                title = "Internship application submitted";
                content = "Your internship application is pending review.";
                category = NotificationCategory.INFO;
            }
            case ONGOING -> {
                title = "Internship status updated";
                content = "Your internship is now marked as ongoing.";
                category = NotificationCategory.INFO;
            }
            case COMPLETED -> {
                title = "Internship completed";
                content = "Your internship has been marked as completed.";
                category = NotificationCategory.SUCCESS;
            }
            case CANCELLED -> {
                title = "Internship cancelled";
                content = "Your internship application has been cancelled.";
                category = NotificationCategory.WARNING;
            }
            default -> {
                return;
            }
        }

        sendIndividual(internship.getStudent().getId(), title, content, category, "/student");
    }

    public void notifySupervisorInternshipAssigned(Internship internship) {
        if (internship == null || internship.getSupervisor() == null || internship.getStudent() == null) {
            return;
        }

        String studentName = internship.getStudent().getFirstName() + " " + internship.getStudent().getLastName();
        String title = "New intern assigned";
        String content = studentName + " has been assigned to you for internship supervision. Please review their reports when submitted.";
        String actionUrl = "/supervisor/report/" + internship.getId();

        sendIndividual(
                internship.getSupervisor().getId(),
                title,
                content,
                NotificationCategory.INFO,
                actionUrl
        );
    }

    public void notifyStudentsActiveSemesterDates(Semester semester) {
        if (semester == null || !Boolean.TRUE.equals(semester.getIsActive())) {
            return;
        }

        String termLabel = semester.getTerm() != null ? semester.getTerm().name() : "term";
        String title = "Semester dates updated";
        String content = String.format(
                "Active semester %d-%d (%s) runs from %s to %s. Please check submission deadlines.",
                semester.getAcademicYearFrom(),
                semester.getAcademicYearTo(),
                termLabel,
                semester.getStartDate(),
                semester.getEndDate()
        );

        sendBroadcast(title, content, NotificationCategory.INFO, NotificationTargetType.ALL_STUDENTS, "/student");
    }

    public void notifySupervisorMagicLinkReady(UUID supervisorId) {
        if (supervisorId == null) {
            return;
        }

        sendIndividual(
                supervisorId,
                "Supervisor access link ready",
                "A new magic login link was generated for your supervisor account. Check your email or contact the coordinator.",
                NotificationCategory.INFO,
                "/supervisor"
        );
    }

    private void notifyAllCoordinators(String title, String content, NotificationCategory category, String actionUrl) {
        List<Coordinator> coordinators = coordinatorRepository.findAll();
        for (Coordinator coordinator : coordinators) {
            sendIndividual(coordinator.getId(), title, content, category, actionUrl);
        }
    }

    private User getUser(UUID userId) {
        if (userId == null) {
            throw new IllegalArgumentException("Current user id is required.");
        }

        return userRepository.findById(userId)
                .orElseThrow(() -> new IllegalArgumentException("User not found with ID: " + userId));
    }

    private void validateExistingUser(UUID userId) {
        getUser(userId);
    }

    private void validateNotificationContent(String title, String content, NotificationCategory category) {
        if (title == null || title.isBlank()) {
            throw new IllegalArgumentException("Notification title is required.");
        }

        if (content == null || content.isBlank()) {
            throw new IllegalArgumentException("Notification content is required.");
        }

        if (category == null) {
            throw new IllegalArgumentException("Notification category is required.");
        }
    }

    private void validateBroadcastTargetType(NotificationTargetType targetType) {
        if (targetType == null) {
            throw new IllegalArgumentException("Notification target type is required.");
        }

        if (targetType == NotificationTargetType.INDIVIDUAL) {
            throw new IllegalArgumentException("Broadcast notifications cannot use target type INDIVIDUAL.");
        }
    }

    private String normalizeActionUrl(String actionUrl) {
        if (actionUrl == null || actionUrl.isBlank()) {
            return null;
        }

        return actionUrl.trim();
    }

    private List<Notification> collectVisibleNotifications(User currentUser, Set<NotificationTargetType> visibleBroadcastTypes) {
        Map<Long, Notification> byId = new LinkedHashMap<>();

        notificationRepository.findByUserIdAndTargetTypeOrderByCreatedAtDesc(
                        currentUser.getId(),
                        NotificationTargetType.INDIVIDUAL)
                .stream()
                .filter(notification -> isVisibleToUser(notification, currentUser))
                .forEach(notification -> byId.put(notification.getId(), notification));

        notificationRepository.findByTargetTypeInOrderByCreatedAtDesc(visibleBroadcastTypes)
                .stream()
                .filter(notification -> isVisibleToUser(notification, currentUser))
                .forEach(notification -> byId.putIfAbsent(notification.getId(), notification));

        return new ArrayList<>(byId.values());
    }

    private Set<NotificationTargetType> getVisibleBroadcastTypes(UserRole userRole) {
        Set<NotificationTargetType> targetTypes = EnumSet.of(NotificationTargetType.GLOBAL);

        if (userRole == UserRole.STUDENT) {
            targetTypes.add(NotificationTargetType.ALL_STUDENTS);
        } else if (userRole == UserRole.COORDINATOR) {
            targetTypes.add(NotificationTargetType.ALL_COORDINATORS);
        }

        return targetTypes;
    }

    private Set<Long> getReadBroadcastIds(UUID userId, List<Notification> notifications) {
        List<Long> broadcastIds = notifications.stream()
                .filter(notification -> notification.getTargetType() != NotificationTargetType.INDIVIDUAL)
                .map(Notification::getId)
                .toList();

        if (broadcastIds.isEmpty()) {
            return Set.of();
        }

        return readReceiptRepository.findReadNotificationIds(userId, broadcastIds);
    }

    private boolean isReadForUser(Notification notification, UUID userId, Set<Long> readBroadcastIds) {
        if (notification.getTargetType() == NotificationTargetType.INDIVIDUAL) {
            return notification.isRead();
        }

        return readBroadcastIds.contains(notification.getId());
    }

    private boolean isVisibleToUser(Notification notification, User user) {
        return switch (notification.getTargetType()) {
            case INDIVIDUAL -> user.getId().equals(notification.getUserId());
            case ALL_STUDENTS -> user.getRole() == UserRole.STUDENT;
            case ALL_COORDINATORS -> user.getRole() == UserRole.COORDINATOR;
            case GLOBAL -> true;
        };
    }

    private NotificationResponseDTO toResponseDTO(Notification notification, boolean read) {
        return new NotificationResponseDTO(
                notification.getId(),
                notification.getTitle(),
                notification.getContent(),
                notification.getActionUrl(),
                notification.getCategory(),
                notification.getTargetType(),
                notification.getCreatedAt(),
                read
        );
    }

    private void pushBroadcast(Notification notification) {
        emitters.forEach((userId, userEmitters) -> {
            UserRole userRole = onlineUserRoles.get(userId);

            if (userRole != null && isTargetVisibleToRole(notification.getTargetType(), userRole)) {
                pushToUser(userId, toResponseDTO(notification, false));
            }
        });
    }

    private boolean isTargetVisibleToRole(NotificationTargetType targetType, UserRole userRole) {
        return switch (targetType) {
            case GLOBAL -> true;
            case ALL_STUDENTS -> userRole == UserRole.STUDENT;
            case ALL_COORDINATORS -> userRole == UserRole.COORDINATOR;
            case INDIVIDUAL -> false;
        };
    }

    private void pushToUser(UUID userId, NotificationResponseDTO notification) {
        List<SseEmitter> userEmitters = emitters.get(userId);

        if (userEmitters == null || userEmitters.isEmpty()) {
            return;
        }

        for (SseEmitter emitter : userEmitters) {
            try {
                emitter.send(SseEmitter.event()
                        .name("notification")
                        .data(notification));
            } catch (IOException | IllegalStateException e) {
                removeEmitter(userId, emitter);
                emitter.completeWithError(e);
            }
        }
    }

    private void removeEmitter(UUID userId, SseEmitter emitter) {
        CopyOnWriteArrayList<SseEmitter> userEmitters = emitters.get(userId);

        if (userEmitters == null) {
            return;
        }

        userEmitters.remove(emitter);

        if (userEmitters.isEmpty()) {
            emitters.remove(userId);
            onlineUserRoles.remove(userId);
        }
    }
}
