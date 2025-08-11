package com.example.spring_security_asymetric_encrytion.event;

import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;
@Getter
@Setter

public class MaintenanceReminderEvent extends SystemEvent{
    private String equipmentId;
    private String equipmentName;
    private String maintenanceType;
    private LocalDateTime scheduledDate;

    public MaintenanceReminderEvent(String equipmentId, String equipmentName, String maintenanceType, LocalDateTime scheduledDate) {
        super(LocalDateTime.now(), "MAINTENANCE_SCHEDULER", "Scheduled maintenance reminder");
        this.equipmentId = equipmentId;
        this.equipmentName = equipmentName;
        this.maintenanceType = maintenanceType;
        this.scheduledDate = scheduledDate;
    }
}
