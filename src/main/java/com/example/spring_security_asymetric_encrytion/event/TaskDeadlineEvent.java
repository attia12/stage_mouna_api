package com.example.spring_security_asymetric_encrytion.event;

import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;

@Getter
@Setter
public class TaskDeadlineEvent extends SystemEvent {
    private String taskId;
    private String taskName;
    private LocalDateTime deadline;
    private String assignedUserId;

    public TaskDeadlineEvent(String taskId, String taskName, LocalDateTime deadline, String assignedUserId) {
        super(LocalDateTime.now(), "TASK_SCHEDULER", "Task deadline approaching");
        this.taskId = taskId;
        this.taskName = taskName;
        this.deadline = deadline;
        this.assignedUserId = assignedUserId;
    }
}
