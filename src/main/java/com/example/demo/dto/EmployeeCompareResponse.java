package com.example.demo.dto;

import com.example.demo.model.Employee;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class EmployeeCompareResponse {
    private Employee primary;
    private Employee secondary;
    private List<Employee> primaryList;
    private List<Employee> secondaryList;

    public static EmployeeCompareResponse ofSingle(Employee primary, Employee secondary) {
        EmployeeCompareResponse r = new EmployeeCompareResponse();
        r.setPrimary(primary);
        r.setSecondary(secondary);
        return r;
    }

    public static EmployeeCompareResponse ofList(List<Employee> primaryList, List<Employee> secondaryList) {
        EmployeeCompareResponse r = new EmployeeCompareResponse();
        r.setPrimaryList(primaryList);
        r.setSecondaryList(secondaryList);
        return r;
    }
}
