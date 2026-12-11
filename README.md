# Text Analysis Platform

A small text analysis platform built with Java 17 and Spring Boot 3.3.5, made of three independently deployable services that other internal services call over REST.

This README covers **Phase 1: Environment & Tooling** (prerequisites, build, test, run, sample requests for every endpoint) and the **Design brief** (service decomposition, API design, performance and limitations).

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

## Design brief

### Request sequence

The diagram shows how one text moves through the services, and how a later statistics read is separate from it. The source is in [`docs/request-sequence.svg`](docs/request-sequence.svg).

![Request sequence: a client posts text to processing, which calls analysis synchronously and reports the word count to statistics asynchronously; a later GET reads statistics](docs/request-sequence.svg)

### Service decomposition

The platform has three services, split by responsibility and by what each one needs to scale on:

- **`text-processing-service`** is the only public entry point. It owns input handling (raw body or upload, UTF-8 decoding, size limit), orchestration, and error mapping for clients. It is I/O-bound: it buffers uploads and waits on the analysis call.
- **`text-analysis-service`** is pure computation. It is stateless and CPU-bound, and it changes only when the text rules change (what a word or a sentence is).
- **`text-statistics-service`** owns the only state: lifetime totals and the 60-second window. It is the only service whose data outlives a request.

Keeping analysis separate lets the CPU-heavy part scale without the I/O-heavy front end, and keeping statistics separate isolates the one stateful component.

Communication is deliberately mixed:

- **Analysis is synchronous REST.** The client needs the result before it can answer.
- **Statistics is asynchronous, fire-and-forget.** The client does not need it, so a slow or failed statistics service must never delay or fail an analysis.

**Scaling and replicas**

- **Analysis:** stateless, so replicas behind a load balancer need no changes. Scale on CPU, with `/actuator/health` as the health check.
- **Processing:** also stateless, so it replicates the same way. Each request holds its whole body in memory, so memory per replica bounds concurrency. The 2 MiB limit must also be enforced at the load balancer, so oversized bodies never reach the service.
- **Statistics:** this is the real problem. Each replica keeps its own totals, so a `GET` answered by one replica can disagree with a `POST` recorded on another. Options, in order of preference:
  1. A shared store. For this size, Redis: `INCRBY` for totals, and a sorted set scored by timestamp for the window, where eviction becomes `ZREMRANGEBYSCORE`. The add, evict and sum must run atomically, for example in a Lua script, to replace the in-process lock.
  2. A single writer with read replicas.
  3. An event stream (for example Kafka) consumed by a statistics service that owns its own store.

The client-side URLs also change. Processing uses fixed base URLs today; with replicas it would point at a load balancer or a service-discovery name. Retries are not implemented. They would be safe for analysis, which has no side effects, but not for statistics writes without idempotency keys.

### API design

| Service | Method and path | Request | Success response |
|---------|-----------------|---------|------------------|
| processing | `POST /api/v1/text-analyses` | `text/plain` body, or `multipart/form-data` with part `file` | `200` analysis result |
| analysis (internal) | `POST /api/v1/analyses` | `application/json`: `{"text": "..."}`, not blank | `200` analysis result |
| statistics | `GET /api/v1/stats` | none | `200` stats |
| statistics (internal) | `POST /api/v1/stats/records` | `application/json`: `{"wordCount": n}`, `n >= 0` | `204` |

Response shapes:

- **Analysis result:** `wordCount`, `characterCount`, `byteCount`, `topWords` (up to 10 of `{word, count}`) and `sentences` (strings).
- **Stats:** `totalWordsProcessed`, `totalTextsProcessed`, `averageWordsPerText`, `averageWordsPerTextLast60Seconds`, `textsProcessedLast60Seconds`. Averages are `0.0` when there is no data.

**Error handling.** All errors are RFC 7807 problem details (`application/problem+json`). The statuses are:

| Status | Meaning |
|--------|---------|
| 400 | Blank or missing text, missing `file` part, invalid JSON or values on internal endpoints |
| 413 | Text or upload larger than 2 MiB |
| 415 | Unsupported `Content-Type` |
| 422 | Content is not valid UTF-8 |
| 502 | Analysis service returned an error (the caller did not cause it) |
| 503 | Analysis service unreachable or timed out |

Statistics failures never appear in the response. The processing service logs them and returns the analysis result.

**Trade-off: asynchronous statistics reporting.** Processing reports each word count in the background, so analysis latency does not include the statistics call, and a statistics outage cannot break analysis. The cost:

- A text is counted only if the publish succeeds. There are no retries and no dead-letter queue, so counts drop during an outage.
- Statistics can lag the analysis response. A `GET` straight after a `POST` may not include that text yet.
- The publisher runs on Spring's auto-configured task executor, whose queue is unbounded. A long statistics outage grows the queue, and therefore memory, without limit.

I chose this because the assignment treats statistics as secondary to the analysis result. The fixes are a bounded queue with a counted drop policy, batched writes, and retries with idempotency keys if counts must be exact.

### Performance

**Bottlenecks, roughly in order of impact:**

1. **Memory per request.** An upload is buffered as bytes, then decoded to a `String`, then analysed, then serialised. Under concurrency, heap use is about the number of in-flight requests times the text size, multiplied by several copies. `text.getBytes(UTF_8)` also copies the whole text again just to get the byte count.
2. **Synchronous hop.** Processing blocks a Tomcat thread for each request while analysis runs, up to the 10 s read timeout. A slow analysis service therefore ties up processing threads.
3. **HTTP connections.** The clients use `SimpleClientHttpRequestFactory`, which has no connection pool. Connection reuse depends on the JDK's basic keep-alive cache, which is limited under concurrency.
4. **Statistics lock.** `StatisticsRegistry` serialises all writes and reads behind one lock. That is cheap at modest rates but becomes a contention point under high load.
5. **Analysis CPU.** A regex pass over the text, a `HashMap` of words, a full sort of the distinct words to take the top 10, and a sentence regex. A bounded heap would make the top-10 step linear in the number of distinct words.
6. **Response size.** The sentence list can be as large as the input, so the response can be as large as the request.

**Improvements to make, in order:**

- Use a single pass in the analyser, a bounded min-heap for the top 10, and compute the byte count from the encoder rather than a second copy.
- Replace the request factory with a pooled client, such as Apache HttpClient 5 behind `RestClient`.
- Give the statistics publisher a bounded queue with a counted drop policy, and batch writes.
- Add an optional flag to omit sentences from the response for callers that only need counts.
- If the project moves to Java 21, consider virtual threads for the blocking calls.

**How to measure**

- **Load:** k6 or Gatling against the processing endpoint, using three text sizes (1 KB, 100 KB and 2 MiB) and concurrency levels of 1, 10, 50 and 200.
- **Metrics:** p50, p95 and p99 latency; throughput; error rate by status; heap after GC; GC pause time; live thread count. Micrometer collects these. Only `health` and `info` are exposed today, so the metrics endpoint and a Prometheus registry dependency would need adding to the `pom.xml` files.
- **Method:** change one thing at a time, run the same script on the same machine, and compare. For allocation hotspots, use JDK Flight Recorder.
- **Statistics:** measure the lag between a `POST` and the stats reflecting it, and the number of counts dropped when the statistics service is stopped during a load run.

### Limitations

- **Sentence splitting** is rule-based. Abbreviations such as `Dr.` or `e.g.` split a sentence. A `.` counts as a decimal point only when digits sit on both sides, so `3.50` and `1.2.3` stay intact.
- **Word counting** is independent of sentence splitting. `3.50` counts as two words (`3` and `50`) while staying in one sentence.
- **Statistics are in memory per replica.** They reset on restart and are not shared between replicas.
- **Statistics are best effort.** Failed publishes are not retried, so the totals can undercount, and they can lag the analysis response.
- **Encodings:** only UTF-8 is accepted. Other encodings are rejected with 422 rather than detected. Only a UTF-8 byte-order mark is stripped.
- **Size limit:** fixed at 2 MiB and held in memory, not streamed.
- **Security:** no authentication, authorisation or rate limiting. The analysis and statistics endpoints are internal, but nothing enforces that. They should sit on a private network.
- **Testing:** there are unit and slice tests only, with no end-to-end tests yet. No coverage figure has been measured.
- **Platform:** Java 17, as set up on this machine.
