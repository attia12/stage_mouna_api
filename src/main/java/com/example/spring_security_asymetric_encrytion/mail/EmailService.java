package com.example.spring_security_asymetric_encrytion.mail;

import com.example.spring_security_asymetric_encrytion.notification.Notification;
import com.example.spring_security_asymetric_encrytion.notification.Priority;
import com.example.spring_security_asymetric_encrytion.user.User;
import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.thymeleaf.TemplateEngine;
import org.thymeleaf.context.Context;

import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.Map;

@Service
@RequiredArgsConstructor
@Slf4j

public class EmailService {
    private final JavaMailSender mailSender;
    private final TemplateEngine templateEngine;

    @Value("${spring.mail.username}")
    private String fromEmail;

    @Value("${app.frontend.url}")
    private String frontendUrl;

    @Async
    public void sendNotificationEmail(User user, Notification notification) {
        try {
            MimeMessage message = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(message, true, "UTF-8");

            helper.setFrom(fromEmail);
            helper.setTo(user.getEmail());

            String subject = buildEmailSubject(notification);
            helper.setSubject(subject);

            String htmlContent = buildEmailContent(user, notification);
            helper.setText(htmlContent, true);

            mailSender.send(message);

            log.info("Email sent successfully to: {}", user.getEmail());
        } catch (MessagingException e) {
            log.error("Failed to send email to: {}", user.getEmail(), e);
        }
    }

    private String buildEmailSubject(Notification notification) {
        String priorityText = notification.getPriority() == Priority.URGENT ? "[URGENT] " : "";
        String typeText = notification.getType().toString();

        return priorityText + "New " + typeText + " Notification";
    }

    private String buildEmailContent(User user, Notification notification) {
        Context context = new Context();
        Map<String, Object> variables = new HashMap<>();

        variables.put("userName", user.getFirstName() + " " + user.getLastName());
        variables.put("notificationType", notification.getType().toString());
        variables.put("priority", notification.getPriority().toString());
        variables.put("message", notification.getMessage());
        variables.put("createdAt", notification.getCreatedAt().format(DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm")));
        variables.put("frontendUrl", frontendUrl);
        variables.put("notificationId", notification.getId());

        // Priority-based styling
        String priorityColor = switch (notification.getPriority()) {
            case URGENT -> "#dc3545";
            case NORMAL -> "#ffc107";
            case LOW -> "#28a745";
        };
        variables.put("priorityColor", priorityColor);

        context.setVariables(variables);

        return templateEngine.process("notification-email", context);
    }

    @Async
    public void sendBatchNotificationEmail(User user, int unreadCount) {
        try {
            MimeMessage message = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(message, true, "UTF-8");

            helper.setFrom(fromEmail);
            helper.setTo(user.getEmail());
            helper.setSubject("You have " + unreadCount + " unread notifications");

            Context context = new Context();
            Map<String, Object> variables = new HashMap<>();
            variables.put("userName", user.getFirstName() + " " + user.getLastName());
            variables.put("unreadCount", unreadCount);
            variables.put("frontendUrl", frontendUrl);

            context.setVariables(variables);
            String htmlContent = templateEngine.process("batch-notification-email", context);
            helper.setText(htmlContent, true);

            mailSender.send(message);

            log.info("Batch notification email sent to: {}", user.getEmail());
        } catch (MessagingException e) {
            log.error("Failed to send batch email to: {}", user.getEmail(), e);
        }
    }
}
