package com.example.demo.service;

import com.example.demo.event.EmployeeEvent;
import com.example.demo.kafka.EmployeeEventProducer;
import com.example.demo.model.Employee;
import com.example.demo.repository.primary.EmployeeWriteRepository;
import com.example.demo.repository.secondary.EmployeeReadRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.util.List;
import java.util.Optional;

@Service
public class EmployeeService {

    private static final Logger log = LoggerFactory.getLogger(EmployeeService.class);
    private static final String CACHE_PREFIX = "employee::";
    private static final Duration CACHE_TTL = Duration.ofMinutes(10);

    private final EmployeeWriteRepository writeRepo;
    private final EmployeeReadRepository readRepo;
    private final EmployeeEventProducer producer;
    private final RedisTemplate<String, Employee> redisTemplate;

    public EmployeeService(EmployeeWriteRepository writeRepo,
                           EmployeeReadRepository readRepo,
                           EmployeeEventProducer producer,
                           @Qualifier("employeeRedisTemplate") RedisTemplate<String, Employee> redisTemplate) {
        this.writeRepo = writeRepo;
        this.readRepo = readRepo;
        this.producer = producer;
        this.redisTemplate = redisTemplate;
    }

    @Transactional("primaryTransactionManager")
    public Employee create(Employee employee) {
        Employee saved = writeRepo.save(employee);
        producer.publish(new EmployeeEvent(
                "CREATED",
                saved.getId(),
                saved.getName(),
                saved.getEmployeeCode(),
                saved.getDepartment(),
                saved.getEmail(),
                saved.getSalary()
        ));
        redisTemplate.delete(CACHE_PREFIX + saved.getId());
        return saved;
    }

    @Transactional(value = "secondaryTransactionManager", readOnly = true)
    public Optional<Employee> findById(Long id) {
        String key = CACHE_PREFIX + id;
        Employee cached = redisTemplate.opsForValue().get(key);
        if (cached != null) {
            log.info("Cache HIT for employee id={}", id);
            return Optional.of(cached);
        }
        log.info("Cache MISS for employee id={}, reading from secondary DB", id);
        Optional<Employee> found = readRepo.findById(id);
        found.ifPresent(e -> redisTemplate.opsForValue().set(key, e, CACHE_TTL));
        return found;
    }

    @Transactional(value = "secondaryTransactionManager", readOnly = true)
    public List<Employee> findAll() {
        return readRepo.findAll();
    }

    @Transactional(value = "secondaryTransactionManager", readOnly = true)
    public List<Employee> findByDepartment(String department) {
        return readRepo.findByDepartment(department);
    }

    public com.example.demo.dto.EmployeeCompareResponse compareById(Long id) {
        Employee primary = writeRepo.findById(id).orElse(null);
        Employee secondary = readRepo.findById(id).orElse(null);
        return com.example.demo.dto.EmployeeCompareResponse.ofSingle(primary, secondary);
    }

    public com.example.demo.dto.EmployeeCompareResponse compareByDepartment(String department) {
        List<Employee> primaryList = writeRepo.findByDepartment(department);
        List<Employee> secondaryList = readRepo.findByDepartment(department);
        return com.example.demo.dto.EmployeeCompareResponse.ofList(primaryList, secondaryList);
    }
}
