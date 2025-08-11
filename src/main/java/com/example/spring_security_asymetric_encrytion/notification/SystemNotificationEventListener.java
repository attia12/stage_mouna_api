package com.example.spring_security_asymetric_encrytion.notification;

import com.example.spring_security_asymetric_encrytion.event.MaintenanceReminderEvent;
import com.example.spring_security_asymetric_encrytion.event.TaskDeadlineEvent;
import com.example.spring_security_asymetric_encrytion.user.User;
import com.example.spring_security_asymetric_encrytion.user.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.event.EventListener;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;

import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.stream.Collectors;

@Component
@RequiredArgsConstructor
@Slf4j
public class SystemNotificationEventListener {
    private final NotificationService notificationService;
    private final UserRepository userRepository;


    @Async
    @EventListener
    public void handleTaskDeadline(TaskDeadlineEvent event) {
        log.info("Handling task deadline event: {}", event.getTaskId());

        String message = String.format(
                "⏰ ÉCHÉANCE TÂCHE: '%s' doit être complétée avant %s",
                event.getTaskName(),
                event.getDeadline().format(DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm"))
        );

        // Notify assigned user
        notificationService.createSystemNotification(
                NotificationType.TASK,
                Priority.NORMAL,
                message,
                List.of(event.getAssignedUserId())
        );
    }

    @Async
    @EventListener
    public void handleMaintenanceReminder(MaintenanceReminderEvent event) {
        log.info("Handling maintenance reminder: {}", event.getEquipmentId());

        // Get maintenance team
        List<User> maintenanceTeam = userRepository.findByRoles_Name("ROLE_USER");

        String message = String.format(
                "🔧 MAINTENANCE PROGRAMMÉE: %s (%s) - Type: %s, Date: %s",
                event.getEquipmentName(),
                event.getEquipmentId(),
                event.getMaintenanceType(),
                event.getScheduledDate().format(DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm"))
        );

        notificationService.createSystemNotification(
                NotificationType.INFO,
                Priority.NORMAL,
                message,
                maintenanceTeam.stream().map(User::getId).collect(Collectors.toList())
        );
    }



}
