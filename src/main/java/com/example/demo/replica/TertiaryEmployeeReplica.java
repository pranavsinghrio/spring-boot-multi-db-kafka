package com.example.demo.replica;

import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Component;

import javax.sql.DataSource;

@Component
public class TertiaryEmployeeReplica extends JdbcEmployeeReplica {

    public TertiaryEmployeeReplica(@Qualifier("tertiaryDataSource") DataSource dataSource) {
        super(dataSource, "tertiary");
    }
}
