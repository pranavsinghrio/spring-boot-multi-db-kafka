package com.example.demo.kafka;

import com.example.demo.event.EmployeeEvent;
import com.example.demo.replica.EmployeeReplica;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class EmployeeEventConsumer {

    private static final Logger log = LoggerFactory.getLogger(EmployeeEventConsumer.class);

    private final List<EmployeeReplica> replicas;

    public EmployeeEventConsumer(List<EmployeeReplica> replicas) {
        this.replicas = replicas;
        log.info("EmployeeEventConsumer wired with {} replica(s): {}",
                replicas.size(),
                replicas.stream().map(EmployeeReplica::name).toList());
    }

    @KafkaListener(topics = "${app.kafka.employee-topic}", groupId = "${spring.kafka.consumer.group-id}")
    public void consume(EmployeeEvent event) {
        log.info("Kafka event received: type={}, id={}, name={}", event.getEventType(), event.getEmployeeId(), event.getName());
        for (EmployeeReplica replica : replicas) {
            try {
                replica.apply(event);
                log.info("  replicated to '{}'", replica.name());
            } catch (Exception ex) {
                log.error("  failed to replicate to '{}': {}", replica.name(), ex.getMessage(), ex);
            }
        }
    }
}
