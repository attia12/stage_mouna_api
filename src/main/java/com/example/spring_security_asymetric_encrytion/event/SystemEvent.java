package com.example.spring_security_asymetric_encrytion.event;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;
@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
public class SystemEvent {
    private LocalDateTime timestamp = LocalDateTime.now();
    private String source;
    private String details;
}
