package com.example.demo.replica;

import com.example.demo.event.EmployeeEvent;

public interface EmployeeReplica {

    String name();

    void apply(EmployeeEvent event);
}
