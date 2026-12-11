# Text Analysis Platform

A small text analysis platform built with Java 17 and Spring Boot 3.3.5. Other internal services call it over REST.

This README covers **Phase 1: Environment & Tooling**: prerequisites, build, test, run, and sample requests. The design brief (service decomposition, API design, performance) will be added later.

> **Status:** The project currently contains the application skeleton and a health endpoint. The text analysis endpoints are added in later commits, and the sample requests below will be extended as they land.

## Prerequisites

| Tool | Version | Notes |
|------|---------|-------|
| JDK  | 17 or newer | Verify with `java -version`. `JAVA_HOME` should point at the JDK. |
| Maven | 3.8 or newer | Verify with `mvn -version`. Maven 3.6.3 also works for this project. |
| Git | any recent version | Only needed to clone the repository. |
| curl | any | Used for the sample requests. Windows 10/11 ships with `curl.exe`. |

No Docker, database or message broker is required at this stage.

## Clone the repository

```powershell
git clone https://github.com/ASoritau/java_springboot_assessment
cd java_springboot_assessment
```

## Build and test

Run the unit tests and build the project:

```powershell
mvn clean verify
```

Run only the tests:

```powershell
mvn test
```

Tests use `@SpringBootTest` with MockMvc, so they start the application context but do not open a network port.

## Run the application

Start the application on port 8080 (set in `src/main/resources/application.properties`):

```powershell
mvn spring-boot:run
```

Or build the executable JAR and run it:

```powershell
mvn clean package -DskipTests
java -jar target\java-springboot-assessment-0.0.1-SNAPSHOT.jar
```

Stop the application with `Ctrl+C`.

To use a different port without editing the file:

```powershell
mvn spring-boot:run "-Dspring-boot.run.arguments=--server.port=8081"
```

## Sample requests

All examples assume the application is running on `http://localhost:8080`.

### Health check

Application health endpoint:

```powershell
curl.exe -i http://localhost:8080/api/health
```

Expected response body:

```json
{"status":"UP"}
```

### Actuator

Spring Boot Actuator health and info endpoints are exposed for operational checks:

```powershell
curl.exe -i http://localhost:8080/actuator/health
curl.exe -i http://localhost:8080/actuator/info
```

The `/actuator/health` response should contain `"status":"UP"`.

## Configuration

| Property | Default | Purpose |
|----------|---------|---------|
| `server.port` | `8080` | HTTP port |
| `spring.application.name` | `java-springboot-assessment` | Application name in logs and metadata |
| `management.endpoints.web.exposure.include` | `health,info` | Actuator endpoints exposed over HTTP |

## Project layout

```
.
├── pom.xml
├── README.md
└── src
    ├── main
    │   ├── java/com/asoritau/assessment
    │   │   ├── AssessmentApplication.java
    │   │   └── controller/HealthController.java
    │   └── resources/application.properties
    └── test
        └── java/com/asoritau/assessment/AssessmentApplicationTests.java
```

## Troubleshooting

- **`mvn` or `java` not recognized:** Add the Maven `bin` directory and the JDK `bin` directory to `PATH`, then open a new terminal.
- **`release version 17 not supported`:** The active JDK is older than 17. Install JDK 17 or newer and point `JAVA_HOME` at it.
- **Port 8080 already in use:** Start the app on another port (see [Run the application](#run-the-application)).
