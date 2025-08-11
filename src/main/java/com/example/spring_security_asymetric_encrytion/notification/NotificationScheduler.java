package com.example.spring_security_asymetric_encrytion.notification;

import com.example.spring_security_asymetric_encrytion.mail.EmailService;
import com.example.spring_security_asymetric_encrytion.user.User;
import com.example.spring_security_asymetric_encrytion.user.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

import java.util.stream.Collectors;

@Component
@RequiredArgsConstructor
@Slf4j
public class NotificationScheduler {
    private final NotificationUserRepository notificationUserRepository;
    private final NotificationRepository notificationRepository;
    private final UserRepository userRepository;
    private final EmailService emailService;
    private final NotificationService notificationService;

    private final ApplicationEventPublisher eventPublisher;

    /**
     * Send daily summary email for users with unread notifications
     * Runs every day at 9 AM
     */
  @Scheduled(cron = "0 0 9 * * ?")
   // @Scheduled(cron = "0 * * * * ?")
    public void sendDailyNotificationSummary() {
        log.info("Starting daily notification summary task");

        List<User> allUsers = userRepository.findAll();

        for (User user : allUsers) {
            long unreadCount = notificationUserRepository
                    .countByUserIdAndStatus(user.getId(), NotificationStatus.UNREAD);

            if (unreadCount > 0) {
                emailService.sendBatchNotificationEmail(user, (int) unreadCount);
                log.info("Sent summary email to {} with {} unread notifications",
                        user.getEmail(), unreadCount);
            }
        }

        log.info("Completed daily notification summary task");
    }

    /**
     * Clean up old read notifications
     * Runs every Sunday at 2 AM
     */
   @Scheduled(cron = "0 0 2 ? * SUN")
  //  @Scheduled(cron = "0 */5 * * * ?")
    @Transactional
    public void cleanupOldNotifications() {
        log.info("Starting notification cleanup task");

        // Define retention period (30 days)
        LocalDateTime cutoffDate = LocalDateTime.now().minusDays(30);

        // Find and delete old read notifications
        List<NotificationUser> oldReadNotifications = notificationUserRepository
                .findByStatusAndReadAtBefore(NotificationStatus.READ, cutoffDate);

        if (!oldReadNotifications.isEmpty()) {
            // Delete the notification-user relationships
            notificationUserRepository.deleteAll(oldReadNotifications);
            log.info("Deleted {} old read notification-user records", oldReadNotifications.size());

            // Clean up orphaned notifications (notifications with no users)
            cleanupOrphanedNotifications();
        }

        log.info("Completed notification cleanup task");
    }

    /**
     * Send hourly reminders for urgent unread notifications
     * Runs every hour at the top of the hour
     */
//    @Scheduled(cron = "0 0 * * * ?")
    @Scheduled(cron = "0 * * * * ?")
    public void sendUrgentNotificationReminders() {
        log.info("Starting urgent notification reminder task");

        List<User> allUsers = userRepository.findAll();

        for (User user : allUsers) {
            // Check for urgent unread notifications older than 1 hour
            LocalDateTime oneHourAgo = LocalDateTime.now().minusHours(1);

            List<NotificationUser> urgentUnread = notificationUserRepository
                    .findUrgentUnreadOlderThan(user.getId(), oneHourAgo);

            if (!urgentUnread.isEmpty()) {
                // Send reminder email for urgent notifications
                log.info("User {} has {} urgent unread notifications",
                        user.getEmail(), urgentUnread.size());

                // You might want to create a specific reminder email method
                emailService.sendBatchNotificationEmail(user, urgentUnread.size());
            }
        }

        log.info("Completed urgent notification reminder task");
    }

    /**
     * Archive old unread notifications
     * Runs every day at 3 AM
     */
   @Scheduled(cron = "0 0 3 * * ?")
   // @Scheduled(cron = "0 */2 * * * ?")
    @Transactional
    public void archiveOldUnreadNotifications() {
        log.info("Starting notification archiving task");

        // Archive unread notifications older than 7 days
        LocalDateTime archiveDate = LocalDateTime.now().minusDays(7);

        List<NotificationUser> oldUnreadNotifications = notificationUserRepository
                .findByStatusAndNotification_CreatedAtBefore(NotificationStatus.UNREAD, archiveDate);

        for (NotificationUser nu : oldUnreadNotifications) {
            nu.setStatus(NotificationStatus.ARCHIVED);
            log.debug("Archived notification {} for user {}",
                    nu.getNotification().getId(), nu.getUser().getId());
        }

        if (!oldUnreadNotifications.isEmpty()) {
            notificationUserRepository.saveAll(oldUnreadNotifications);
            log.info("Archived {} old unread notifications", oldUnreadNotifications.size());
        }

        log.info("Completed notification archiving task");
    }

    /**
     * Generate weekly notification report
     * Runs every Monday at 8 AM
     */
   @Scheduled(cron = "0 0 8 ? * MON")
  //  @Scheduled(cron = "0 * * * * ?")
    public void generateWeeklyNotificationReport() {
        log.info("Starting weekly notification report generation");

        LocalDateTime weekStart = LocalDateTime.now().minusDays(7);

        // Log statistics for monitoring
        long totalNotifications = notificationRepository.countByCreatedAtAfter(weekStart);
        long totalUnread = notificationUserRepository.countByStatus(NotificationStatus.UNREAD);
        long totalRead = notificationUserRepository.countByStatus(NotificationStatus.READ);

        log.info("Weekly Report - Total new: {}, Unread: {}, Read: {}",
                totalNotifications, totalUnread, totalRead);

        // You could also send this report via email to admins

        log.info("Completed weekly notification report generation");
    }

    /**
     * Helper method to clean up orphaned notifications
     */
    private void cleanupOrphanedNotifications() {
        List<Notification> allNotifications = notificationRepository.findAll();
        int deletedCount = 0;

        for (Notification notification : allNotifications) {
            List<NotificationUser> recipients = notificationUserRepository
                    .findByNotificationId(notification.getId());

            if (recipients.isEmpty()) {
                notificationRepository.delete(notification);
                deletedCount++;
                log.debug("Deleted orphaned notification: {}", notification.getId());
            }
        }

        if (deletedCount > 0) {
            log.info("Deleted {} orphaned notifications", deletedCount);
        }
    }

    /**
     * Daily maintenance reminders at 7 AM
     */
    @Scheduled(cron = "0 * * * * ?")
   // @Scheduled(cron = "0 0 7 * * ?") // Every day at 7 AM
    public void sendMaintenanceReminders() {
        log.info("Sending daily maintenance reminders...");


        List<User> technicians = userRepository.findByRoles_Name("ROLE_USER");
        log.info("Found technicians: {}", technicians.stream()
                .map(user -> user.getId() + " " +user.getFirstName() + " " + user.getLastName() + " (" + user.getEmail() + ")")
                .collect(Collectors.joining(", ")));
        if (!technicians.isEmpty()) {
            notificationService.createSystemNotification(
                    NotificationType.INFO,
                    Priority.NORMAL,
                    " Rappel: Vérifiez le planning de maintenance pour aujourd'hui",
                    technicians.stream().map(User::getId).collect(Collectors.toList())
            );
        }
    }




}
