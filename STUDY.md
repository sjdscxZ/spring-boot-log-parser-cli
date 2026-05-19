# STUDY — spring-boot-log-parser-cli

## Headline claims
1. "Java CLI with picocli for flags + help."
2. "Streams huge logs without loading into memory."
3. "Three output formats (CSV / JSON / summary)."

## Q&A

**Q1. Why picocli over JCommander or args4j?**
- Annotations on a single class — minimal boilerplate.
- Auto-generates `--help` and `--version` with `mixinStandardHelpOptions`.
- Builds reflective fallback OR can pre-process at compile time via annotation processor (faster startup).
- Native-image friendly (matters for GraalVM build).

**Q2. Why the regex over a parser combinator?**
Spring Boot's log format is stable and simple. Regex is 10x less code. If we needed to handle multiple formats (logback custom patterns, JSON logs), a strategy pattern with multiple regex variants would beat a parser combinator.

**Q3. Why a shaded uber-jar?**
End user runs `java -jar log-parser.jar` — no Maven repo, no classpath ceremony. Trade-off: the jar is ~5MB instead of ~50KB. For a CLI tool, that's fine.

**Q4. Streaming — can it actually handle a 10GB log?**
Yes. `Files.lines` returns a lazy `Stream<String>` — each line is processed and released. The `matched` ArrayList grows, but only with lines that match the filter (WARN+ by default), so memory is bounded by error rate, not file size.

**Q5. Stack trace handling?**
Currently each line is matched independently. A stack trace's `at com.foo.Bar(...)` lines don't match the regex and get dropped. Improvement: detect lines starting with whitespace + `at ` or `Caused by:`, and append to the previous matched LogLine's `msg`.

**Q6. Could this be a Spring Boot plugin?**
Not naturally — CLI use-case is independent of any Spring app. But a sister project could be a `/actuator/logs` endpoint that runs the same parser server-side and returns JSON.

## Gaps
- No multiline stack-trace stitching.
- No streaming-only output (loads all matches into memory before writing).
- No native-image build.
- Tests cover 3 happy paths but no malformed-line resilience test.
