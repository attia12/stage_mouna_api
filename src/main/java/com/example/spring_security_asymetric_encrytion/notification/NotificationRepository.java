package com.example.spring_security_asymetric_encrytion.notification;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;

public interface NotificationRepository extends JpaRepository<Notification, String> {
    @Query("SELECT n FROM Notification n WHERE " +
            "(:type IS NULL OR n.type = :type) AND " +
            "(:priority IS NULL OR n.priority = :priority) AND " +
            "(:startDate IS NULL OR n.createdAt >= :startDate) AND " +
            "(:endDate IS NULL OR n.createdAt <= :endDate)")
    Page<Notification> findByFilters(@Param("type") NotificationType type,
                                     @Param("priority") Priority priority,
                                     @Param("startDate") LocalDateTime startDate,
                                     @Param("endDate") LocalDateTime endDate,
                                     Pageable pageable);

    List<Notification> findBySentBySystemTrue();

    List<Notification> findByCreatedById(String userId);

    long countByCreatedAtAfter(LocalDateTime createdAt);
}
