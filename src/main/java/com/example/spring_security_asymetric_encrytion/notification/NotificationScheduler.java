package com.example.spring_security_asymetric_encrytion.notification;

import com.example.spring_security_asymetric_encrytion.mail.EmailService;
import com.example.spring_security_asymetric_encrytion.user.User;
import com.example.spring_security_asymetric_encrytion.user.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
@RequiredArgsConstructor
@Slf4j
public class NotificationScheduler {
    private final NotificationUserRepository notificationUserRepository;
    private final UserRepository userRepository;
    private final EmailService emailService;

    /**
     * Send daily summary email for users with unread notifications
     * Runs every day at 9 AM
     */
    @Scheduled(cron = "0 0 9 * * ?")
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
    public void cleanupOldNotifications() {
        log.info("Starting notification cleanup task");

        // Delete read notifications older than 30 days
        // Implementation depends on your retention policy

        log.info("Completed notification cleanup task");
    }
}
