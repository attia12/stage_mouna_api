package com.example.spring_security_asymetric_encrytion.notification;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface NotificationUserRepository extends JpaRepository<NotificationUser, String> {
    @Query("SELECT nu FROM NotificationUser nu " +
            "JOIN FETCH nu.notification n " +
            "WHERE nu.user.id = :userId AND " +
            "(:status IS NULL OR nu.status = :status) AND " +
            "(:type IS NULL OR n.type = :type) AND " +
            "(:priority IS NULL OR n.priority = :priority) AND " +
            "(:startDate IS NULL OR n.createdAt >= :startDate) AND " +
            "(:endDate IS NULL OR n.createdAt <= :endDate) " +
            "ORDER BY n.createdAt DESC")
    Page<NotificationUser> findByUserIdWithFilters(@Param("userId") String userId,
                                                   @Param("status") NotificationStatus status,
                                                   @Param("type") NotificationType type,
                                                   @Param("priority") Priority priority,
                                                   @Param("startDate") LocalDateTime startDate,
                                                   @Param("endDate") LocalDateTime endDate,
                                                   Pageable pageable);

    List<NotificationUser> findByUserIdAndStatus(String userId, NotificationStatus status);

    @Query("SELECT COUNT(nu) FROM NotificationUser nu WHERE nu.user.id = :userId AND nu.status = :status")
    long countByUserIdAndStatus(@Param("userId") String userId, @Param("status") NotificationStatus status);

    Optional<NotificationUser> findByNotificationIdAndUserId(String notificationId, String userId);

    @Modifying
    @Query("UPDATE NotificationUser nu SET nu.status = :status WHERE nu.user.id = :userId")
    int markAllAsReadForUser(@Param("userId") String userId, @Param("status") NotificationStatus status);

    List<NotificationUser> findByNotificationId(String notificationId);
}
