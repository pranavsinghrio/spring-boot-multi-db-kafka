package com.example.demo.replica;

import com.example.demo.event.EmployeeEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.jdbc.core.JdbcTemplate;

import javax.sql.DataSource;

public abstract class JdbcEmployeeReplica implements EmployeeReplica {

    private static final Logger log = LoggerFactory.getLogger(JdbcEmployeeReplica.class);

    private static final String UPSERT_SQL = """
            INSERT INTO employee (id, name, employee_code, department, email, salary)
            VALUES (?, ?, ?, ?, ?, ?)
            ON DUPLICATE KEY UPDATE
              name = VALUES(name),
              employee_code = VALUES(employee_code),
              department = VALUES(department),
              email = VALUES(email),
              salary = VALUES(salary)
            """;

    private static final String DELETE_SQL = "DELETE FROM employee WHERE id = ?";

    private final JdbcTemplate jdbc;
    private final String name;

    protected JdbcEmployeeReplica(DataSource dataSource, String name) {
        this.jdbc = new JdbcTemplate(dataSource);
        this.name = name;
    }

    @Override
    public String name() {
        return name;
    }

    @Override
    public void apply(EmployeeEvent event) {
        switch (event.getEventType()) {
            case "CREATED", "UPDATED" -> jdbc.update(
                    UPSERT_SQL,
                    event.getEmployeeId(),
                    event.getName(),
                    event.getEmployeeCode(),
                    event.getDepartment(),
                    event.getEmail(),
                    event.getSalary()
            );
            case "DELETED" -> jdbc.update(DELETE_SQL, event.getEmployeeId());
            default -> log.warn("Replica '{}' ignoring unknown eventType: {}", name, event.getEventType());
        }
    }
}
