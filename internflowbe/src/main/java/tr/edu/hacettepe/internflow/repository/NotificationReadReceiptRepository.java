package tr.edu.hacettepe.internflow.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import tr.edu.hacettepe.internflow.entity.NotificationReadReceipt;

import java.util.Collection;
import java.util.Set;
import java.util.UUID;

@Repository
public interface NotificationReadReceiptRepository extends JpaRepository<NotificationReadReceipt, Long> {

    boolean existsByUserIdAndNotificationId(UUID userId, Long notificationId);

    @Query("""
            select r.notification.id
            from NotificationReadReceipt r
            where r.userId = :userId
              and r.notification.id in :notificationIds
            """)
    Set<Long> findReadNotificationIds(
            @Param("userId") UUID userId,
            @Param("notificationIds") Collection<Long> notificationIds);
}
