# spring-boot-log-parser-cli

Tiny but useful Java CLI that parses **Spring Boot log files**, filters by level, and emits **CSV**, **JSON**, or a **summary** report. Built with picocli + Apache Commons CSV + Jackson.

## Build

```bash
mvn package
# → target/log-parser.jar (shaded uber-jar with all dependencies)
```

## Usage

```bash
# Summary of WARN+ from a file
java -jar target/log-parser.jar -i samples/app.log

# CSV output to file
java -jar target/log-parser.jar -i samples/app.log -f csv -o errors.csv

# JSON output, INFO level and above
java -jar target/log-parser.jar -i samples/app.log -f json -l INFO

# Streaming from stdin
tail -f /var/log/myapp.log | java -jar target/log-parser.jar
```

### Options

| Flag | Description | Default |
|---|---|---|
| `-i, --input` | Log file (or read from stdin) | stdin |
| `-o, --output` | Output file (or stdout) | stdout |
| `-f, --format` | `csv`, `json`, or `summary` | `summary` |
| `-l, --level` | Min level (TRACE..FATAL) | `WARN` |
| `-h, --help` | Show help | – |
| `-V, --version` | Show version | – |

## Sample summary output

```
Total matching lines: 3
By level:
  WARN   2
  ERROR  1
Top 5 loggers:
      1  com.sjdscxz.demo.UserController
      1  com.sjdscxz.demo.HealthChecker
      1  o.h.engine.jdbc.spi.SqlExceptionHelper
```

## Sample CSV output

```csv
timestamp,level,pid,thread,logger,message
2024-09-21 10:15:24.001,WARN,1234,main,o.h.engine.jdbc.spi.SqlExceptionHelper,SQL Warning: 1287, SQLState: 01000
2024-09-21 10:15:24.500,ERROR,1234,http-nio-8080-exec-1,com.sjdscxz.demo.UserController,NullPointerException at UserController.java:42
```

## Design

- **Spring Boot default log pattern** parsed via a single regex (`LINE`).
- **Streaming**: reads via `Files.lines` / `BufferedReader` — works on huge logs without loading them entirely.
- **picocli** handles flags, help, version, validation.
- **Shaded uber-jar** so users only need Java + `log-parser.jar`.

## Why this matters

- Quickly triage production logs without needing ELK / Splunk.
- Convert to CSV for ad-hoc spreadsheet analysis.
- Convert to JSON to pipe into `jq` for advanced filtering.

## Roadmap

- [ ] GraalVM native-image build for sub-50ms startup
- [ ] Multiline stack-trace stitching (currently a stacktrace becomes 1 unmatched line per frame)
- [ ] Time-window filter (`--since 1h`)
- [ ] Histogram mode (errors per minute)

## License

MIT — see [LICENSE](LICENSE).
