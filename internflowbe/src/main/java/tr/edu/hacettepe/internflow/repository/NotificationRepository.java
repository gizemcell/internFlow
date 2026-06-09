package tr.edu.hacettepe.internflow.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import tr.edu.hacettepe.internflow.entity.Notification;
import tr.edu.hacettepe.internflow.entity.enums.NotificationTargetType;

import java.util.Collection;
import java.util.List;
import java.util.UUID;

@Repository
public interface NotificationRepository extends JpaRepository<Notification, Long> {

    List<Notification> findByUserIdAndTargetTypeOrderByCreatedAtDesc(UUID userId, NotificationTargetType targetType);

    List<Notification> findByTargetTypeInOrderByCreatedAtDesc(Collection<NotificationTargetType> targetTypes);

    long countByUserIdAndTargetTypeAndReadFalse(UUID userId, NotificationTargetType targetType);

    List<Notification> findByUserIdAndTargetTypeAndReadFalse(UUID userId, NotificationTargetType targetType);

    @Query("""
            select count(n)
            from Notification n
            where n.targetType in :targetTypes
              and not exists (
                  select 1
                  from NotificationReadReceipt r
                  where r.notification = n
                    and r.userId = :userId
              )
            """)
    long countUnreadBroadcastNotifications(
            @Param("userId") UUID userId,
            @Param("targetTypes") Collection<NotificationTargetType> targetTypes);
}
