package com.example.demo.replica;

import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Component;

import javax.sql.DataSource;

@Component
public class SecondaryEmployeeReplica extends JdbcEmployeeReplica {

    public SecondaryEmployeeReplica(@Qualifier("secondaryDataSource") DataSource dataSource) {
        super(dataSource, "secondary");
    }
}
