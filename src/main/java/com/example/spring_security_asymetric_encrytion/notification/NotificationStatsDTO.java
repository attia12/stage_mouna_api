package com.example.spring_security_asymetric_encrytion.notification;

import lombok.*;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class NotificationStatsDTO {
    private long totalNotifications;
    private long unreadCount;
    private long readCount;
    private long urgentUnreadCount;
}
