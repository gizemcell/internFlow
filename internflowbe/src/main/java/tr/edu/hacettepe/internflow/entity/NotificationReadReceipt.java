package tr.edu.hacettepe.internflow.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(
        name = "notification_read_receipts",
        uniqueConstraints = @UniqueConstraint(
                name = "uk_notification_read_receipt_user_notification",
                columnNames = {"user_id", "notification_id"}
        )
)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class NotificationReadReceipt {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "user_id", nullable = false)
    private UUID userId;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "notification_id", nullable = false)
    private Notification notification;

    @Column(name = "read_at", nullable = false)
    private LocalDateTime readAt;
}
