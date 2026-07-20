# Demo - Two DB Spring Boot

Spring Boot service to demo write/read DB separation with Redis caching and Kafka event based replication.

- POST goes to primary DB (`db_prim`)
- GET reads from secondary DB (`db_seco`) with Redis cache on top
- On every create, an event is published to Kafka. A consumer listens and syncs the row to all configured replica DBs.

## Setup

Prerequisites:

- Java 17+
- MySQL running on localhost:3306, user `root` / pass `avantika`
- 3 databases: `db_prim`, `db_seco`, `db_teco`
- Redis on localhost:6379
- Kafka on localhost:9092

On Mac:

```
brew install mysql redis kafka
brew services start mysql
brew services start redis
brew services start kafka
```

Create the databases and Kafka topic:

```
mysql -uroot -pavantika -e "CREATE DATABASE db_prim; CREATE DATABASE db_seco; CREATE DATABASE db_teco;"

/opt/homebrew/opt/kafka/bin/kafka-topics --bootstrap-server localhost:9092 \
  --create --topic employee-events --partitions 1 --replication-factor 1
```

The `db_prim` and `db_seco` tables will be auto-created by Hibernate on first boot. For `db_teco` (which is a write-only sink, no JPA), create the table manually:

```
mysql -uroot -pavantika db_teco -e "CREATE TABLE employee (id BIGINT PRIMARY KEY, name VARCHAR(255) NOT NULL, employee_code VARCHAR(255) UNIQUE, department VARCHAR(255), email VARCHAR(255), salary DOUBLE);"
```

## Run

```
./mvnw spring-boot:run
```

App starts on http://localhost:8080

Swagger UI at http://localhost:8080/swagger-ui.html

## Endpoints

| Method | Path | What it does |
|--------|------|--------------|
| POST | /employees | Create employee (writes to db_prim, publishes Kafka event) |
| GET | /employees/{id} | Fetch by id (Redis first, then db_seco) |
| GET | /employees | List all (from db_seco) |
| GET | /employees?department=X | Filter by department (from db_seco) |
| GET | /employees/compare/{id} | Fetch same id from both DBs (for debugging) |
| GET | /employees/compare?department=X | List by department from both DBs |

## Quick test

```
# 1. Create
curl -X POST http://localhost:8080/employees \
  -H "Content-Type: application/json" \
  -d '{"name":"Pranav","employeeCode":"EMP001","department":"Engineering","email":"p@x.com","salary":85000}'

# 2. Fetch (first call hits db_seco, second is served from Redis)
curl http://localhost:8080/employees/1
curl http://localhost:8080/employees/1

# 3. Verify all 3 DBs got the row via Kafka replication
mysql -uroot -pavantika -e "SELECT * FROM db_prim.employee; SELECT * FROM db_seco.employee; SELECT * FROM db_teco.employee;"

# 4. Watch Kafka events live
/opt/homebrew/opt/kafka/bin/kafka-console-consumer \
  --bootstrap-server localhost:9092 --topic employee-events --from-beginning
```

## How the two-DB routing works

Each DataSource has its own EntityManagerFactory and TransactionManager. Repositories are wired to a specific DB by their package path:

- `com.example.demo.repository.primary` -> db_prim
- `com.example.demo.repository.secondary` -> db_seco

Set up in `PrimaryDataSourceConfig` and `SecondaryDataSourceConfig` via `@EnableJpaRepositories(basePackages = ...)`.

In the service layer, we pick the right transaction manager explicitly:

```java
@Transactional("primaryTransactionManager")           // for writes
@Transactional("secondaryTransactionManager", readOnly = true)  // for reads
```

## How replication works

`EmployeeEventConsumer` autowires a `List<EmployeeReplica>`. Every `@Component` that implements `EmployeeReplica` gets added to the list automatically. On every event, the consumer loops through and applies it to each one.

To add a new replica DB (say `db_qeco`):

1. Add datasource props to `application.properties`:
   ```
   spring.datasource.quaternary.jdbc-url=jdbc:mysql://localhost:3306/db_qeco
   spring.datasource.quaternary.username=root
   spring.datasource.quaternary.password=avantika
   spring.datasource.quaternary.driver-class-name=com.mysql.cj.jdbc.Driver
   ```

2. Create a `DataSource` bean in a new config file:
   ```java
   @Configuration
   public class QuaternaryDataSourceConfig {
       @Bean(name = "quaternaryDataSource")
       @ConfigurationProperties("spring.datasource.quaternary")
       public DataSource quaternaryDataSource() {
           return DataSourceBuilder.create().build();
       }
   }
   ```

3. Create a replica component:
   ```java
   @Component
   public class QuaternaryEmployeeReplica extends JdbcEmployeeReplica {
       public QuaternaryEmployeeReplica(@Qualifier("quaternaryDataSource") DataSource ds) {
           super(ds, "quaternary");
       }
   }
   ```

4. Create the `employee` table in the new DB.

Restart. No changes to service, controller, consumer, or existing configs.

## Notes

- Replica writes use raw JDBC with MySQL's `ON DUPLICATE KEY UPDATE` (upsert). Using JPA `save()` would regenerate the ID because of `GenerationType.IDENTITY`, breaking replication.
- Redis uses JDK serialization (Employee implements Serializable). Boot 4.1 ships Jackson 3, which isn't compatible with Spring Data Redis's Jackson2JsonRedisSerializer.
- Since replication is async, there is a small consistency window after a write where the secondary DB doesn't have the row yet. If a GET happens in that window, it'll 404. To fix this, populate the cache on write, or read from primary for recently-written IDs.
- In real production, `db_seco` should be a native MySQL replica of `db_prim` using binlog replication. The Kafka-based approach here is useful when downstream DBs are in different clusters or aren't MySQL.
