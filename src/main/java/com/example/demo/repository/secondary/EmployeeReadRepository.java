package com.example.demo.repository.secondary;

import com.example.demo.model.Employee;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface EmployeeReadRepository extends JpaRepository<Employee, Long> {
    List<Employee> findByDepartment(String department);
}
