package com.example.spring_security_asymetric_encrytion.notification;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.*;

import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder


public class CreateNotificationDTO {
    @NotNull(message = "Type is required")
    private NotificationType type;

    @NotNull(message = "Priority is required")
    private Priority priority;

    @NotBlank(message = "Message is required")
    private String message;

    @NotEmpty(message = "Recipients are required")
    private List<String> recipientIds; // User IDs

    private boolean sentBySystem = false;
}
