package com.example.spring_security_asymetric_encrytion.notification;

import com.example.spring_security_asymetric_encrytion.user.User;
import jakarta.persistence.*;
import lombok.*;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.LastModifiedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

import java.time.LocalDateTime;
import java.util.List;

@Entity
@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@Builder

@EntityListeners(AuditingEntityListener.class)
public class Notification {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private String id;
    @Enumerated(EnumType.STRING)
    private NotificationType type; // e.g., ALERT, TASK, INFO

    @Enumerated(EnumType.STRING)
    private Priority priority; // e.g., URGENT, NORMAL

    private String message; // Detailed content


    @CreatedDate
    @Column(name = "created_at",updatable = false,nullable = false)

    private LocalDateTime createdAt;
    @LastModifiedDate
    @Column(name = "updated_at",insertable = false)
    private LocalDateTime updatedAt;

    private boolean sentBySystem; // True if automatic, false if manual

    @ManyToOne
    private User createdBy; // Null if system-generated

    @OneToMany(mappedBy = "notification")
    private List<NotificationUser> recipients;
}
