package com.example.demo.event;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class EmployeeEvent {
    private String eventType;
    private Long employeeId;
    private String name;
    private String employeeCode;
    private String department;
    private String email;
    private Double salary;
}
