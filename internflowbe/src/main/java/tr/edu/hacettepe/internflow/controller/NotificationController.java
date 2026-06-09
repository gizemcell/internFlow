package tr.edu.hacettepe.internflow.controller;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;
import tr.edu.hacettepe.internflow.dto.CreateBroadcastNotificationRequestDTO;
import tr.edu.hacettepe.internflow.dto.CreateIndividualNotificationRequestDTO;
import tr.edu.hacettepe.internflow.dto.MarkAllReadResponseDTO;
import tr.edu.hacettepe.internflow.dto.MarkReadResponseDTO;
import tr.edu.hacettepe.internflow.dto.NotificationResponseDTO;
import tr.edu.hacettepe.internflow.dto.UnreadCountResponseDTO;
import tr.edu.hacettepe.internflow.service.CurrentUserResolver;
import tr.edu.hacettepe.internflow.service.NotificationService;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/notifications")
public class NotificationController {

    private final NotificationService notificationService;
    private final CurrentUserResolver currentUserResolver;

    public NotificationController(
            NotificationService notificationService,
            CurrentUserResolver currentUserResolver) {
        this.notificationService = notificationService;
        this.currentUserResolver = currentUserResolver;
    }

    @GetMapping
    public ResponseEntity<List<NotificationResponseDTO>> getNotifications(
            @RequestParam(required = false) UUID userId,
            @RequestHeader(value = "X-User-Id", required = false) String userIdHeader) {
        return ResponseEntity.ok(notificationService.getNotifications(currentUserResolver.resolve(userId, userIdHeader)));
    }

    @PatchMapping("/{id}/read")
    public ResponseEntity<MarkReadResponseDTO> markAsRead(
            @PathVariable Long id,
            @RequestParam(required = false) UUID userId,
            @RequestHeader(value = "X-User-Id", required = false) String userIdHeader) {
        return ResponseEntity.ok(notificationService.markAsRead(id, currentUserResolver.resolve(userId, userIdHeader)));
    }

    @PatchMapping("/read-all")
    public ResponseEntity<MarkAllReadResponseDTO> markAllAsRead(
            @RequestParam(required = false) UUID userId,
            @RequestHeader(value = "X-User-Id", required = false) String userIdHeader) {
        return ResponseEntity.ok(notificationService.markAllAsRead(currentUserResolver.resolve(userId, userIdHeader)));
    }

    @GetMapping("/unread-count")
    public ResponseEntity<UnreadCountResponseDTO> getUnreadCount(
            @RequestParam(required = false) UUID userId,
            @RequestHeader(value = "X-User-Id", required = false) String userIdHeader) {
        return ResponseEntity.ok(notificationService.getUnreadCount(currentUserResolver.resolve(userId, userIdHeader)));
    }

    @GetMapping(value = "/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public ResponseEntity<SseEmitter> subscribe(
            @RequestParam(required = false) UUID userId,
            @RequestHeader(value = "X-User-Id", required = false) String userIdHeader) {
        return ResponseEntity.ok()
                .contentType(MediaType.TEXT_EVENT_STREAM)
                .body(notificationService.subscribe(currentUserResolver.resolve(userId, userIdHeader)));
    }

    @PostMapping("/individual")
    public ResponseEntity<NotificationResponseDTO> createIndividualNotification(
            @RequestParam UUID authorId,
            @Valid @RequestBody CreateIndividualNotificationRequestDTO request) {
        notificationService.validateNotificationSender(authorId);

        NotificationResponseDTO notification = notificationService.sendIndividual(
                request.getUserId(),
                request.getTitle(),
                request.getContent(),
                request.getCategory(),
                request.getActionUrl()
        );

        return new ResponseEntity<>(notification, HttpStatus.CREATED);
    }

    @PostMapping("/broadcast")
    public ResponseEntity<NotificationResponseDTO> createBroadcastNotification(
            @RequestParam UUID authorId,
            @Valid @RequestBody CreateBroadcastNotificationRequestDTO request) {
        notificationService.validateNotificationSender(authorId);

        NotificationResponseDTO notification = notificationService.sendBroadcast(
                request.getTitle(),
                request.getContent(),
                request.getCategory(),
                request.getTargetType(),
                request.getActionUrl()
        );

        return new ResponseEntity<>(notification, HttpStatus.CREATED);
    }

}
