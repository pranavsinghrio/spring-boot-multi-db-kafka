package com.example.demo.kafka;

import com.example.demo.event.EmployeeEvent;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

@Component
public class EmployeeEventProducer {

    private final KafkaTemplate<String, EmployeeEvent> kafkaTemplate;

    @Value("${app.kafka.employee-topic}")
    private String topic;

    public EmployeeEventProducer(KafkaTemplate<String, EmployeeEvent> kafkaTemplate) {
        this.kafkaTemplate = kafkaTemplate;
    }

    public void publish(EmployeeEvent event) {
        kafkaTemplate.send(topic, String.valueOf(event.getEmployeeId()), event);
    }
}
