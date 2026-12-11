# Text Analysis Platform

A small text analysis platform built with Java 17 and Spring Boot 3.3.5, made of three independently deployable services that other internal services call over REST.

This README covers **Phase 1: Environment & Tooling**: prerequisites, build, test, run, and sample requests for every endpoint. The design brief (service decomposition, API design, performance) will be added later.

## Services

| Service | Port | Role |
|---------|------|------|
| `text-processing-service` | 8080 | Public entry point. Accepts raw text or an uploaded text file, has it analyzed, and reports the word count to the statistics service. |
| `text-analysis-service` | 8081 | Stateless. Counts words, characters and bytes, returns the top 10 words and the sentences. |
| `text-statistics-service` | 8082 | Keeps service statistics: total words, average words per text, average words per text in the last 60 seconds. |

```
client --> text-processing-service --(REST, sync)-----> text-analysis-service
                     |
                     +--------------(REST, async)-----> text-statistics-service <-- client (GET /api/v1/stats)
```

Each service has its own Maven module and Spring Boot application, and shares no code with the others.

## Prerequisites

| Tool | Version | Notes |
|------|---------|-------|
| JDK  | 17 or newer | Verify with `java -version`. `JAVA_HOME` should point at the JDK. |
| Maven | 3.8 or newer | Verify with `mvn -version`. Maven 3.6.3 also works for this project. |
| Git | any recent version | Only needed to clone the repository. |
| curl | any | Used for the sample requests. Windows 10/11 ships with `curl.exe`. |

No Docker, database or message broker is required.

## Clone the repository

```powershell
git clone https://github.com/ASoritau/java_springboot_assessment
cd java_springboot_assessment
```

## Build and test

From the repository root, build all three services and run their tests:

```powershell
mvn clean verify
```

Run only the tests:

```powershell
mvn test
```

Run the tests of a single service:

```powershell
mvn -pl text-analysis-service test
```

Each service has its own suite, and no test needs the other services to be running. The processing service's tests replace the analysis and statistics services with mocks, so they need no network.

## Run the services

Build the executable JARs once:

```powershell
mvn clean package -DskipTests
```

Then start each service in its own terminal. Start order does not matter, but the analysis service must be up before the first text is submitted.

```powershell
java -jar text-analysis-service\target\text-analysis-service-0.0.1-SNAPSHOT.jar
```

```powershell
java -jar text-statistics-service\target\text-statistics-service-0.0.1-SNAPSHOT.jar
```

```powershell
java -jar text-processing-service\target\text-processing-service-0.0.1-SNAPSHOT.jar
```

Alternatively, run a service straight from Maven (one terminal each):

```powershell
mvn -pl text-analysis-service spring-boot:run
mvn -pl text-statistics-service spring-boot:run
mvn -pl text-processing-service spring-boot:run
```

Stop a service with `Ctrl+C`.

To change a port or the addresses the processing service uses to reach the others, pass Spring properties or environment variables:

```powershell
java -jar text-analysis-service\target\text-analysis-service-0.0.1-SNAPSHOT.jar --server.port=9081
java -jar text-processing-service\target\text-processing-service-0.0.1-SNAPSHOT.jar --services.analysis.base-url=http://localhost:9081
```

## Sample requests

All examples assume the default ports. Use `curl.exe` (not the PowerShell `curl` alias) on Windows.

### Health checks (all services)

```powershell
curl.exe http://localhost:8080/actuator/health
curl.exe http://localhost:8081/actuator/health
curl.exe http://localhost:8082/actuator/health
```

Each returns `{"status":"UP"}`.

### `POST /api/v1/text-analyses` (processing service): raw text

Send plain text in the body with `Content-Type: text/plain`. The text is read as UTF-8.

```powershell
curl.exe -X POST http://localhost:8080/api/v1/text-analyses -H "Content-Type: text/plain" --data-binary "The cat sat. The dog sat too. It is a well-known fact."
```

Response (`200 OK`):

```json
{
  "wordCount": 12,
  "characterCount": 54,
  "byteCount": 54,
  "topWords": [
    {"word": "sat", "count": 2},
    {"word": "the", "count": 2},
    {"word": "a", "count": 1}
  ],
  "sentences": ["The cat sat", "The dog sat too", "It is a well-known fact"]
}
```

`topWords` holds up to 10 entries (shortened above), ordered by count descending and then alphabetically.

Sentences end at `.`, `!`, `?`, `;` or `...` (a run such as `?!` or `...` ends one sentence). The terminator is not included in the returned sentence. A `.` between two digits is treated as a decimal point, so `3.50` stays inside one sentence. Abbreviations such as `Dr.` are not recognised and will split a sentence.

### `POST /api/v1/text-analyses` (processing service): uploaded file

Send a `multipart/form-data` request with the file in the `file` part. Create a sample file first:

```powershell
Set-Content -Path sample.txt -Value "one two two three three three. Second sentence here." -Encoding utf8NoBOM
curl.exe -X POST http://localhost:8080/api/v1/text-analyses -F "file=@sample.txt"
```

The response has the same shape as for raw text.

### `GET /api/v1/stats` (statistics service)

```powershell
curl.exe http://localhost:8082/api/v1/stats
```

Response (`200 OK`):

```json
{
  "totalWordsProcessed": 21,
  "totalTextsProcessed": 2,
  "averageWordsPerText": 10.5,
  "averageWordsPerTextLast60Seconds": 10.5,
  "textsProcessedLast60Seconds": 2
}
```

Averages are `0.0` when there is no data. Statistics live in memory and reset when the statistics service restarts.

### `POST /api/v1/analyses` (analysis service, internal)

Called by the processing service; it can also be called directly. Takes JSON.

```powershell
curl.exe -X POST http://localhost:8081/api/v1/analyses -H "Content-Type: application/json" -d "{\"text\":\"Hello world. Hello again.\"}"
```

### `POST /api/v1/stats/records` (statistics service, internal)

Called by the processing service after each analyzed text; it can also be called directly. Returns `204 No Content`.

```powershell
curl.exe -i -X POST http://localhost:8082/api/v1/stats/records -H "Content-Type: application/json" -d "{\"wordCount\":5}"
```

### Error responses

Errors use RFC 7807 problem details (`application/problem+json`). For example:

```powershell
curl.exe -i -X POST http://localhost:8080/api/v1/text-analyses -H "Content-Type: text/plain" --data-binary " "
```

returns `400 Bad Request` with `"detail":"Text must not be empty"`.

| Status | When |
|--------|------|
| 400 | Empty or blank text, missing `file` part, invalid JSON or values on the internal endpoints |
| 413 | Text or file larger than 2 MiB |
| 415 | Unsupported `Content-Type` (use `text/plain` or `multipart/form-data`) |
| 422 | Content is not valid UTF-8 text (for example a binary file) |
| 502 | The analysis service returned an error |
| 503 | The analysis service is unreachable |

If the statistics service is down, text analysis still succeeds; that data point is not counted and a warning is logged.

## Configuration

| Property | Service | Default | Purpose |
|----------|---------|---------|---------|
| `server.port` | all | 8080 / 8081 / 8082 | HTTP port |
| `services.analysis.base-url` | processing | `http://localhost:8081` | Where to reach the analysis service |
| `services.stats.base-url` | processing | `http://localhost:8082` | Where to reach the statistics service |
| `services.analysis.connect-timeout` / `read-timeout` | processing | `2s` / `10s` | Timeouts for analysis calls |
| `services.stats.connect-timeout` / `read-timeout` | processing | `1s` / `2s` | Timeouts for statistics calls |
| `text-processing.max-bytes` | processing | `2097152` | Maximum accepted raw text size |
| `spring.servlet.multipart.max-file-size` | processing | `2MB` | Maximum uploaded file size |

## Project layout

```
.
├── pom.xml                      parent build (modules only)
├── README.md
├── text-processing-service      public API, orchestration
├── text-analysis-service        counts, top words, sentences
└── text-statistics-service      totals and rolling 60-second averages
```

## Troubleshooting

- **`mvn` or `java` not recognized:** Add the Maven `bin` directory and the JDK `bin` directory to `PATH`, then open a new terminal.
- **`release version 17 not supported`:** The active JDK is older than 17. Install JDK 17 or newer and point `JAVA_HOME` at it.
- **Port already in use:** Start the service on another port (see [Run the services](#run-the-services)).
- **`503 Service Unavailable` from the processing service:** The analysis service is not running or is not reachable at `services.analysis.base-url`.
- **`422` on text with accented characters from a Windows terminal:** The terminal sent non-UTF-8 bytes. Send the text from a UTF-8 file with `--data-binary "@file.txt"` instead.
