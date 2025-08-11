package com.example.spring_security_asymetric_encrytion.notification;

import com.example.spring_security_asymetric_encrytion.mail.EmailService;
import com.example.spring_security_asymetric_encrytion.user.User;
import com.example.spring_security_asymetric_encrytion.user.UserRepository;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
@Transactional

public class NotificationService {
    private final UserRepository userRepository;
    private final NotificationRepository notificationRepository;
    private final NotificationUserRepository notificationUserRepository;
    private final SimpMessagingTemplate messagingTemplate;
    private final EmailService emailService;
    /**
     * Create a notification (manual or system-generated)
     */
    public NotificationResponseDTO createNotification(CreateNotificationDTO dto) {
        User creator = null;

        if (!dto.isSentBySystem()) {
            Authentication auth = SecurityContextHolder.getContext().getAuthentication();
            creator = userRepository.findByEmailIgnoreCase(auth.getName())
                    .orElseThrow(() -> new RuntimeException("User not found"));
        }

        // Create notification
        Notification notification = Notification.builder()
                .type(dto.getType())
                .priority(dto.getPriority())
                .message(dto.getMessage())
                .sentBySystem(dto.isSentBySystem())
                .createdBy(creator)
                .build();

        notification = notificationRepository.save(notification);

        // Create notification-user relationships
        List<NotificationUser> recipients = new ArrayList<>();
        for (String userId : dto.getRecipientIds()) {
            User user = userRepository.findById(userId)
                    .orElseThrow(() -> new RuntimeException("User not found: " + userId));

            NotificationUser notificationUser = NotificationUser.builder()
                    .notification(notification)
                    .user(user)
                    .status(NotificationStatus.UNREAD)
                    .build();

            recipients.add(notificationUser);
        }

        notificationUserRepository.saveAll(recipients);

        // Send real-time notifications via WebSocket
        for (NotificationUser nu : recipients) {
            sendRealTimeNotification(nu);

            // Send email for urgent notifications
            if (dto.getPriority() == Priority.URGENT) {
                emailService.sendNotificationEmail(nu.getUser(), notification);
            }
        }

        return convertToResponseDTO(notification, recipients.get(0));
    }

    /**
     * Get notifications for current user with filters
     */
    public Page<NotificationResponseDTO> getUserNotifications(NotificationFilterDTO filter) {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        User currentUser = userRepository.findByEmailIgnoreCase(auth.getName())
                .orElseThrow(() -> new RuntimeException("User not found"));

        Pageable pageable = PageRequest.of(filter.getPage(), filter.getSize());

        Page<NotificationUser> notifications = notificationUserRepository.findByUserIdWithFilters(
                currentUser.getId(),
                filter.getStatus(),
                filter.getType(),
                filter.getPriority(),
                filter.getStartDate() != null,  // hasStartDate
                filter.getStartDate(),
                filter.getEndDate() != null,    // hasEndDate
                filter.getEndDate(),
                pageable
        );

        return notifications.map(this::convertToResponseDTO);
    }
    /**
     * Mark notification as read
     */
    public NotificationResponseDTO markAsRead(String notificationId) {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        User currentUser = userRepository.findByEmailIgnoreCase(auth.getName())
                .orElseThrow(() -> new RuntimeException("User not found"));

        NotificationUser notificationUser = notificationUserRepository
                .findByNotificationIdAndUserId(notificationId, currentUser.getId())
                .orElseThrow(() -> new RuntimeException("Notification not found"));

        if (notificationUser.getStatus() == NotificationStatus.UNREAD) {
            notificationUser.setStatus(NotificationStatus.READ);
            notificationUser.setReadAt(LocalDateTime.now());
            notificationUserRepository.save(notificationUser);

            // Send WebSocket update
            sendStatusUpdate(currentUser.getId());
        }

        return convertToResponseDTO(notificationUser);
    }

    /**
     * Mark all notifications as read for current user
     */
    public void markAllAsRead() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        User currentUser = userRepository.findByEmailIgnoreCase(auth.getName())
                .orElseThrow(() -> new RuntimeException("User not found"));

        List<NotificationUser> unreadNotifications = notificationUserRepository
                .findByUserIdAndStatus(currentUser.getId(), NotificationStatus.UNREAD);

        LocalDateTime now = LocalDateTime.now();
        unreadNotifications.forEach(nu -> {
            nu.setStatus(NotificationStatus.READ);
            nu.setReadAt(now);
        });

        notificationUserRepository.saveAll(unreadNotifications);

        // Send WebSocket update
        sendStatusUpdate(currentUser.getId());
    }

    /**
     * Get notification statistics for current user
     */
    public NotificationStatsDTO getNotificationStats() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        User currentUser = userRepository.findByEmailIgnoreCase(auth.getName())
                .orElseThrow(() -> new RuntimeException("User not found"));

        long unreadCount = notificationUserRepository
                .countByUserIdAndStatus(currentUser.getId(), NotificationStatus.UNREAD);

        long readCount = notificationUserRepository
                .countByUserIdAndStatus(currentUser.getId(), NotificationStatus.READ);

        // Count urgent unread - Fixed parameters
        Page<NotificationUser> urgentUnread = notificationUserRepository.findByUserIdWithFilters(
                currentUser.getId(),
                NotificationStatus.UNREAD,
                null,
                Priority.URGENT,
                false,  // hasStartDate
                null,   // startDate
                false,  // hasEndDate
                null,   // endDate
                PageRequest.of(0, Integer.MAX_VALUE)
        );

        return NotificationStatsDTO.builder()
                .totalNotifications(unreadCount + readCount)
                .unreadCount(unreadCount)
                .readCount(readCount)
                .urgentUnreadCount(urgentUnread.getTotalElements())
                .build();
    }
    /**
     * Create system notification (for automated alerts)
     */
    public void createSystemNotification(NotificationType type, Priority priority,
                                         String message, List<String> recipientIds) {
        CreateNotificationDTO dto = CreateNotificationDTO.builder()
                .type(type)
                .priority(priority)
                .message(message)
                .recipientIds(recipientIds)
                .sentBySystem(true)
                .build();

        createNotification(dto);
    }

    /**
     * Send real-time notification via WebSocket
     */
    private void sendRealTimeNotification(NotificationUser notificationUser) {
        NotificationResponseDTO dto = convertToResponseDTO(notificationUser);
        String destination = "/queue/notifications/" + notificationUser.getUser().getId();
        messagingTemplate.convertAndSend(destination, dto);

        log.info("Sent real-time notification to user: {}", notificationUser.getUser().getId());
    }

    /**
     * Send notification status update via WebSocket
     */
    private void sendStatusUpdate(String userId) {
        NotificationStatsDTO stats = getNotificationStatsForUser(userId);
        String destination = "/queue/notification-stats/" + userId;
        messagingTemplate.convertAndSend(destination, stats);
    }

    private NotificationStatsDTO getNotificationStatsForUser(String userId) {
        long unreadCount = notificationUserRepository.countByUserIdAndStatus(userId, NotificationStatus.UNREAD);
        long readCount = notificationUserRepository.countByUserIdAndStatus(userId, NotificationStatus.READ);

        return NotificationStatsDTO.builder()
                .totalNotifications(unreadCount + readCount)
                .unreadCount(unreadCount)
                .readCount(readCount)
                .build();
    }
    private NotificationResponseDTO convertToResponseDTO(NotificationUser notificationUser) {
        return convertToResponseDTO(notificationUser.getNotification(), notificationUser);
    }

    private NotificationResponseDTO convertToResponseDTO(Notification notification, NotificationUser notificationUser) {
        String creatorName = notification.isSentBySystem()
                ? "System"
                : (notification.getCreatedBy() != null
                ? notification.getCreatedBy().getFirstName() + " " + notification.getCreatedBy().getLastName()
                : "Unknown");

        return NotificationResponseDTO.builder()
                .id(notification.getId())
                .type(notification.getType())
                .priority(notification.getPriority())
                .message(notification.getMessage())
                .status(notificationUser.getStatus())
                .createdAt(notification.getCreatedAt())
                .readAt(notificationUser.getReadAt())
                .sentBySystem(notification.isSentBySystem())
                .createdByName(creatorName)
                .createdById(notification.getCreatedBy() != null ? notification.getCreatedBy().getId() : null)
                .build();
    }
}
