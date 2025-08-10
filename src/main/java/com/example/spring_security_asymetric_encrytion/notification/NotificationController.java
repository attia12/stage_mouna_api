package com.example.spring_security_asymetric_encrytion.notification;


import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/notifications")
@RequiredArgsConstructor
@Tag(name = "Notification Management", description = "APIs for managing notifications")
public class NotificationController {
    private final NotificationService notificationService;

    @PostMapping
//    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER')")
    @Operation(summary = "Create a new notification")
    @ApiResponse(responseCode = "201", description = "Notification created successfully")
    public ResponseEntity<NotificationResponseDTO> createNotification(
            @Valid @RequestBody CreateNotificationDTO dto) {
        NotificationResponseDTO notification = notificationService.createNotification(dto);
        return ResponseEntity.status(HttpStatus.CREATED).body(notification);
    }

    @GetMapping
    @Operation(summary = "Get user notifications with filters")
    @ApiResponse(responseCode = "200", description = "Notifications retrieved successfully")
    public ResponseEntity<Page<NotificationResponseDTO>> getUserNotifications(
            @ModelAttribute NotificationFilterDTO filter) {
        Page<NotificationResponseDTO> notifications = notificationService.getUserNotifications(filter);
        return ResponseEntity.ok(notifications);
    }

    @PutMapping("/{id}/read")
    @Operation(summary = "Mark notification as read")
    @ApiResponse(responseCode = "200", description = "Notification marked as read")
    public ResponseEntity<NotificationResponseDTO> markAsRead(@PathVariable String id) {
        NotificationResponseDTO notification = notificationService.markAsRead(id);
        return ResponseEntity.ok(notification);
    }

    @PutMapping("/mark-all-read")
    @Operation(summary = "Mark all notifications as read")
    @ApiResponse(responseCode = "204", description = "All notifications marked as read")
    public ResponseEntity<Void> markAllAsRead() {
        notificationService.markAllAsRead();
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/stats")
    @Operation(summary = "Get notification statistics")
    @ApiResponse(responseCode = "200", description = "Statistics retrieved successfully")
    public ResponseEntity<NotificationStatsDTO> getNotificationStats() {
        NotificationStatsDTO stats = notificationService.getNotificationStats();
        return ResponseEntity.ok(stats);
    }
}
