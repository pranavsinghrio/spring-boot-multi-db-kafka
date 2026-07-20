package com.example.demo.controller;

import com.example.demo.dto.EmployeeCompareResponse;
import com.example.demo.model.Employee;
import com.example.demo.service.EmployeeService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/employees")
public class EmployeeController {

    private final EmployeeService employeeService;

    public EmployeeController(EmployeeService employeeService) {
        this.employeeService = employeeService;
    }

    @PostMapping
    public ResponseEntity<Employee> create(@RequestBody Employee employee) {
        return ResponseEntity.ok(employeeService.create(employee));
    }

    @GetMapping("/{id}")
    public ResponseEntity<Employee> get(@PathVariable Long id) {
        return employeeService.findById(id)
                .map(ResponseEntity::ok)
                .orElseGet(() -> ResponseEntity.notFound().build());
    }

    @GetMapping
    public ResponseEntity<List<Employee>> list(@RequestParam(required = false) String department) {
        if (department != null && !department.isBlank()) {
            return ResponseEntity.ok(employeeService.findByDepartment(department));
        }
        return ResponseEntity.ok(employeeService.findAll());
    }

    @GetMapping("/compare/{id}")
    public ResponseEntity<EmployeeCompareResponse> compareById(@PathVariable Long id) {
        return ResponseEntity.ok(employeeService.compareById(id));
    }

    @GetMapping("/compare")
    public ResponseEntity<EmployeeCompareResponse> compareByDepartment(@RequestParam String department) {
        return ResponseEntity.ok(employeeService.compareByDepartment(department));
    }
}
